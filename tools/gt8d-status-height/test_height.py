import contextlib
import hashlib
import io
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

import height


LOCAL_APP_DATA = Path.cwd() / "test-local-app-data"
ADB = LOCAL_APP_DATA / "Android" / "Sdk" / "platform-tools" / "adb.exe"
SERIAL = "private-device.example:5555"
OVERLAY = "com.android.shell:YLuncherTop446"
LIST = ("shell", "cmd", "overlay", "list", "--user", "0", "android")
LOOKUPS = [
    ("shell", "cmd", "overlay", "lookup", "--user", "0", "android", f"android:dimen/{name}")
    for name in ("status_bar_height_default", "status_bar_height_portrait")
]
DUMP = ("shell", "cmd", "overlay", "dump", "--user", "0", OVERLAY)
DISABLE = ("shell", "cmd", "overlay", "disable", "--user", "0", OVERLAY)
APPLY = ("shell", "-T", "sh")
MKTEMP = ("shell", "mktemp", "-d", "/data/local/tmp/ylheight.XXXXXXXX")
DIRECTORY = "/data/local/tmp/ylheight.aBcDe123"
REMOTE_DEX = f"{DIRECTORY}/Gt8dStatusHeight.dex"
REGISTER = ("shell", f"CLASSPATH={REMOTE_DEX}", "app_process", "/system/bin",
            "Gt8dStatusHeight", "register0")
CLEANUP = ("shell", f'rm -f {REMOTE_DEX}; rc=$?; rmdir {DIRECTORY} || exit 1; exit "$rc"')
VALID_DUMP = (
    "  mTargetPackageName.....: android\r\n"
    "  mIsFabricated..........: true\r\n"
    "    0x01050304 -> dimension 0x00000001 (dimen/status_bar_height_default)\r\n"
    "    0x01050306 -> dimension 0x00000001 (dimen/status_bar_height_portrait)\r\n"
)


class HeightTests(unittest.TestCase):
    def setUp(self):
        self.responses = {
            ("devices",): f"List of devices attached\r\n{SERIAL}\tdevice\r\n\r\n",
            ("shell", "getprop", "ro.product.device"): "lito\r\n",
            ("shell", "getprop", "ro.product.model"): "Lito for arm64\r\n",
            ("shell", "getprop", "ro.build.version.sdk"): "35\r\n",
            ("shell", "id", "-u"): "0\r\n",
            ("shell", "am", "get-current-user"): "0\r\n",
            ("shell", "cmd", "user", "list"): "Users:\r\n\tUserInfo{0:Owner:c13} running\r\n",
            DUMP: VALID_DUMP,
        }
        self.calls = []
        self.scripts = []
        self.state("")
        self.enterContext(patch.dict(height.os.environ, {"LOCALAPPDATA": str(LOCAL_APP_DATA)}))
        self.enterContext(patch.object(height.subprocess, "run", side_effect=self.run_adb))

    def state(self, mark):
        self.responses[LIST] = f"android\r\n[{mark}] {OVERLAY}\r\n" if mark else "android\r\n"
        for lookup in LOOKUPS:
            self.responses[lookup] = "0.0dip\r\n" if mark == "x" else "24.0dip\r\n"

    def run_adb(self, argv, *, input, capture_output, check, timeout):
        self.assertEqual(argv[0], str(ADB))
        self.assertTrue(capture_output)
        self.assertFalse(check)
        self.assertGreater(timeout, 0)
        if argv[1:] == ["devices"]:
            command = ("devices",)
        else:
            self.assertEqual(argv[1:3], ["-s", SERIAL])
            command = tuple(argv[3:])
        self.calls.append(command)
        if command == APPLY:
            self.assertGreaterEqual(timeout, 30)
            self.scripts.append(input.decode("ascii"))
        else:
            self.assertEqual(input, b"")
        self.assertIn(command, self.responses)
        response = self.responses[command]
        if callable(response):
            response = response()
        returncode = 0
        if isinstance(response, int):
            returncode, response = response, ""
        return subprocess.CompletedProcess(argv, returncode, response.encode(), SERIAL.encode())

    def invoke(self, *args):
        output, errors = io.StringIO(), io.StringIO()
        with contextlib.redirect_stdout(output), contextlib.redirect_stderr(errors):
            result = height.main(list(args))
        self.assertNotIn(SERIAL, output.getvalue() + errors.getvalue())
        return result, output.getvalue(), errors.getvalue()

    def dex(self):
        directory = Path(self.enterContext(tempfile.TemporaryDirectory()))
        path = directory / "Gt8dStatusHeight.dex"
        path.write_bytes(b"test fixture")
        self.enterContext(patch.object(height, "DEX_PATH", path))
        return path

    def test_rejects_invalid_arguments_before_adb(self):
        for args in (("enable",), ("status", "apply"), ("--help",)):
            with self.subTest(args=args):
                self.assertEqual(self.invoke(*args)[0], 2)
        self.assertEqual(self.calls, [])

    def test_rejects_unavailable_or_multiple_devices(self):
        for rows in ("", f"{SERIAL}\tunauthorized\r\n", f"{SERIAL}\toffline\r\n",
                     f"{SERIAL}\tdevice\r\nother\tunauthorized\r\n",
                     f"{SERIAL}\tdevice\r\nother\toffline\r\n",
                     f"{SERIAL}\tdevice\r\nother\tdevice\r\n"):
            with self.subTest(rows=rows):
                self.calls.clear()
                self.responses[("devices",)] = "List of devices attached\r\n" + rows
                self.assertEqual(self.invoke("apply")[0], 1)
                self.assertEqual(self.calls, [("devices",)])

    def test_rejects_wrong_device_credentials_or_users(self):
        for command, response in (
            (("shell", "getprop", "ro.product.device"), "other"),
            (("shell", "getprop", "ro.product.model"), "other"),
            (("shell", "getprop", "ro.build.version.sdk"), "34"),
            (("shell", "id", "-u"), "2000"),
            (("shell", "am", "get-current-user"), "10"),
            (("shell", "cmd", "user", "list"), "Users:\nUserInfo{0:Owner:c13}\nUserInfo{10:Other:10}"),
            (("shell", "cmd", "user", "list"), "Users:\nUserInfo{10:Other:10}"),
            (("shell", "cmd", "user", "list"), ""),
        ):
            with self.subTest(command=command, response=response):
                self.calls.clear()
                original = self.responses[command]
                self.responses[command] = response
                self.assertEqual(self.invoke("restore")[0], 1)
                self.assertNotIn(LIST, self.calls)
                self.responses[command] = original

    def test_default_and_status_are_read_only(self):
        for args, mark, expected in (
            ((), "", "24.0dip（未登録）"),
            (("status",), " ", "24.0dip（無効）"),
            (("status",), "x", "0.0dip（有効）"),
        ):
            with self.subTest(args=args, mark=mark):
                self.state(mark)
                self.calls.clear()
                result, output, errors = self.invoke(*args)
                self.assertEqual(result, 0)
                self.assertIn(expected, output)
                self.assertEqual(errors, "")
                self.assertEqual(self.calls[7:], [LIST, *LOOKUPS])

    def test_rejects_unknown_inconsistent_or_failed_state(self):
        self.responses[LIST] = f"android\r\n[---] {OVERLAY}\r\n"
        self.assertEqual(self.invoke("restore")[0], 1)
        self.state("x")
        self.responses[LOOKUPS[1]] = "24.0dip\r\n"
        self.assertEqual(self.invoke("restore")[0], 1)
        self.state("x")
        self.responses[LOOKUPS[0]] = 5
        self.assertEqual(self.invoke("status")[0], 1)
        self.assertNotIn(DUMP, self.calls)

    def test_restore_is_noop_when_unregistered_or_disabled(self):
        for mark in ("", " "):
            with self.subTest(mark=mark):
                self.calls.clear()
                self.state(mark)
                self.assertEqual(self.invoke("restore")[0], 0)
                self.assertEqual(self.calls[7:], [LIST, *LOOKUPS])

    def test_restore_verifies_both_heights_after_disabling(self):
        def disable():
            self.state(" ")
            return ""

        self.state("x")
        self.responses[DISABLE] = disable
        result, output, errors = self.invoke("restore")
        self.assertEqual(result, 0)
        self.assertIn("36px", output)
        self.assertEqual(errors, "")
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, DUMP, DISABLE, LIST, *LOOKUPS])

    def test_restore_reports_failed_height_verification(self):
        def disable():
            self.state(" ")
            self.responses[LOOKUPS[1]] = "0.0dip"
            return ""

        self.state("x")
        self.responses[DISABLE] = disable
        self.assertEqual(self.invoke("restore")[0], 1)
        self.assertEqual(self.calls[-3:], [LIST, *LOOKUPS])

    def test_refuses_wrong_overlay_dump_before_enabling_or_disabling(self):
        for action, mark in (("apply", " "), ("restore", "x")):
            for dump in (
                VALID_DUMP.replace("android\r\n", "other\r\n"),
                VALID_DUMP.replace("true", "false"),
                VALID_DUMP.replace("0x00000001", "0x00001401", 1),
                VALID_DUMP + "0x01050308 -> dimension 0x00000001 (dimen/other)\r\n",
                VALID_DUMP.splitlines()[0],
            ):
                with self.subTest(action=action, dump=dump):
                    self.calls.clear()
                    self.state(mark)
                    self.responses[DUMP] = dump
                    self.assertEqual(self.invoke(action)[0], 1)
                    self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, DUMP])

    def test_apply_is_noop_when_enabled(self):
        self.state("x")
        self.assertEqual(self.invoke("apply")[0], 0)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS])

    def test_bad_local_dex_hash_prevents_transfer(self):
        self.dex()
        result, _, errors = self.invoke("apply")
        self.assertEqual(result, 1)
        self.assertIn("SHA-256", errors)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS])

    def registration_responses(self):
        path = self.dex()
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        self.enterContext(patch.object(height, "DEX_SHA256", digest))
        push = ("push", str(path), REMOTE_DEX)
        checksum = ("shell", "sha256sum", REMOTE_DEX)
        chmod = ("shell", "chmod", "0444", REMOTE_DEX)
        self.responses.update({
            MKTEMP: DIRECTORY + "\r\n",
            push: "",
            checksum: f"{digest}  {REMOTE_DEX}\r\n",
            chmod: "",
            CLEANUP: "",
        })
        return [MKTEMP, push, checksum, chmod, REGISTER]

    def test_bad_remote_dex_hash_cleans_up_without_registering(self):
        steps = self.registration_responses()
        self.responses[steps[2]] = f"{'0' * 64}  {REMOTE_DEX}\r\n"
        self.assertEqual(self.invoke("apply")[0], 1)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, *steps[:3], CLEANUP])

    def test_invalid_remote_directory_prevents_transfer_and_removal(self):
        self.registration_responses()
        self.responses[MKTEMP] = f"{DIRECTORY}/..\r\n"
        self.assertEqual(self.invoke("apply")[0], 1)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, MKTEMP])

    def test_failed_transfer_cleans_up_only_temporary_paths(self):
        steps = self.registration_responses()
        self.responses[steps[1]] = 6
        result, _, errors = self.invoke("apply")
        self.assertEqual(result, 1)
        self.assertIn("DEXの転送", errors)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, *steps[:2], CLEANUP])

    def test_failed_registration_attempts_cleanup_and_reports_both_failures(self):
        steps = self.registration_responses()
        self.responses[REGISTER] = 7
        self.responses[CLEANUP] = 8
        result, _, errors = self.invoke("apply")
        self.assertEqual(result, 1)
        self.assertIn("無効登録", errors)
        self.assertIn("片付け", errors)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, *steps, CLEANUP])

    def test_new_registration_is_checked_and_cleaned_up_before_apply(self):
        def register():
            self.state(" ")
            return ""

        steps = self.registration_responses()
        self.responses[REGISTER] = register
        self.responses[APPLY] = ""
        self.assertEqual(self.invoke("apply")[0], 0)
        self.assertEqual(self.calls[7:],
                         [LIST, *LOOKUPS, *steps, LIST, *LOOKUPS, CLEANUP, DUMP, APPLY])

    def test_apply_checks_preconditions_and_clears_temporary_flags_before_success(self):
        self.state(" ")
        self.responses[APPLY] = ""
        self.assertEqual(self.invoke("apply")[0], 0)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, DUMP, APPLY])
        script, = self.scripts
        self.assertNotIn("\r", script)
        self.assertTrue(script.endswith("\n"))
        markers = (
            "power=$(dumpsys power)", "mWakefulness=Awake", "flags_clear || exit 61",
            "StatusBarIconControllerImpl", r"grep -Ec '\((camera|microphone)\).*visible=false'",
            "audio=$(dumpsys audio)", "grep -Ec ' piid:.*state:started'",
            'pid=$(pidof com.android.systemui)', "overlay_is '[ ]' && heights_are 24.0dip",
            'trap cleanup EXIT', "trap 'exit 70' HUP INT TERM PIPE",
            "/system/bin/setsid /system/bin/nohup", "sleep 9;",
            "timeout 4 cmd statusbar send-disable-flag none && exit 0",
            'kill -0 "$watch"', "icons=1", "send-disable-flag system-icons || exit 71",
            "sleep 1 || exit 71", "enable=1", 'timeout 5 cmd overlay enable --user 0 "$overlay"',
            "sleep 3 || exit 72", "send-disable-flag none || exit 73",
            'wait "$watch" || exit 73', "overlay_is '[x]' && heights_are 0.0dip && flags_clear",
            'after_pid=$(pidof com.android.systemui)', '[ "$after_pid" = "$pid" ]',
        )
        end = 0
        for marker in markers:
            end = script.index(marker, end) + len(marker)
        for marker in ("mDisabled1=0x0", "mDisabled2=0x0", "status_bar_height_default",
                       "status_bar_height_portrait"):
            self.assertIn(marker, script)

    def test_apply_failure_uses_guarded_device_cleanup_and_reports_error(self):
        self.state(" ")
        self.responses[APPLY] = 74
        result, output, errors = self.invoke("apply")
        self.assertEqual(result, 1)
        self.assertEqual(output, "")
        self.assertIn("終了値 74", errors)
        self.assertEqual(self.calls[7:], [LIST, *LOOKUPS, DUMP, APPLY])
        script, = self.scripts
        cleanup = script.split("cleanup() {\n", 1)[1].split("\n}", 1)[0]
        self.assertIn('if [ "$icons" -eq 1 ]; then\n'
                      '        timeout 4 cmd statusbar send-disable-flag none || rc=75', cleanup)
        self.assertIn('if [ "$enable" -eq 1 ]; then\n'
                      '        timeout 5 cmd overlay disable --user 0 "$overlay" || rc=75', cleanup)
        self.assertIn('wait "$watch" || rc=75', cleanup)
        self.assertIn('exit "$rc"', cleanup)
        self.assertTrue(script.rstrip().endswith("enable=0"))


if __name__ == "__main__":
    unittest.main()
