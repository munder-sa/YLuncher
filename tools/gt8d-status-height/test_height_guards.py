from pathlib import Path
import re
import subprocess
import unittest
from unittest.mock import Mock, patch

import height


OVERLAY = "com.android.shell:YLuncherTop446"


class HeightGuardTests(unittest.TestCase):
    def test_rejects_invalid_listing_before_looking_up_heights(self):
        for listing in (
            "", "[x] android.example", "com.android.systemui\n[ ] android.example",
            "Error: unable to query overlays", "android\nError: service unavailable",
            "android\ncom.android.systemui\n[x] android.example", f"android\n[?] {OVERLAY}",
            f"android\n[ ] {OVERLAY}\n[x] {OVERLAY}",
            "android\n[x] android.example\n[x] android.example",
        ):
            with self.subTest(listing=listing):
                adb = Mock(spec=height.Adb)
                adb.shell.return_value = listing
                with self.assertRaises(height.HeightError):
                    height.read_state(adb)
                adb.shell.assert_called_once_with("cmd", "overlay", "list", "--user", "0",
                                                  "android", label="登録一覧の取得")

    def test_reads_device_listing_with_similar_ids(self):
        listing = ("android\r\n--- android.auto_generated_characteristics_rro\r\n"
                   f"[x] {OVERLAY}.other\r\n[ ] other.{OVERLAY}\r\n"
                   "[x] com.android.shell.YLuncherTop446\r\n")
        for target, value, state in (
            ("", "24.0dip", "未登録"),
            (f"[ ] {OVERLAY}", "24.0dip", "無効"),
            (f"[x] {OVERLAY}", "0.0dip", "有効"),
        ):
            with self.subTest(state=state):
                adb = Mock(spec=height.Adb)
                adb.shell.side_effect = [listing + target, value, value]
                self.assertEqual(height.read_state(adb), state)
                self.assertEqual(adb.shell.call_count, 3)

    def test_only_apply_reports_specific_exit_reasons_without_raw_output(self):
        adb = height.Adb("fake-adb")
        with (patch.object(height, "read_state", return_value="無効"),
              patch.object(height, "check_overlay"),
              patch.object(height.subprocess, "run") as run):
            for code, reason in (
                (60, "画面の点灯"), (61, "ほかの一時抑制"), (62, "カメラまたはマイク"),
                (63, "音声の使用状態を確認できません"), (64, "起動を確認できません"),
                (65, "SystemUIのPID"), (66, "適用前の登録状態と高さ"),
                (71, "アイコンの一時抑制に失敗"), (72, "高さの有効化"),
                (73, "一時抑制の解除"), (74, "PIDの維持"), (75, "高さの復旧"), (1, ""),
            ):
                with self.subTest(code=code):
                    run.return_value = subprocess.CompletedProcess([], code, b"raw-out", b"raw-err")
                    with self.assertRaises(height.HeightError) as apply_error:
                        height.change_height(adb, "apply", height.DEX_PATH)
                    prefix = f"高さの適用と確認に失敗しました（終了値 {code}）。"
                    message = str(apply_error.exception)
                    self.assertTrue(message.startswith(prefix), message)
                    if reason:
                        self.assertIn(reason, message[len(prefix):])
                    else:
                        self.assertEqual(message, prefix)
                    self.assertNotIn("raw-", message)
                    with self.assertRaises(height.HeightError) as other_error:
                        adb.shell("cmd", "overlay", "list", label="登録一覧の取得")
                    self.assertEqual(str(other_error.exception),
                                     f"登録一覧の取得に失敗しました（終了値 {code}）。")


FAKE_ANDROID = r"""
PATH=/dev/null
scenario=$1
overlay_id=com.android.shell:YLuncherTop446
enabled=0
suppressed=0

printf() {
    local argument
    for argument in "$@"; do
        [ "${#argument}" -lt 131072 ] || return 1
    done
    builtin printf "$@"
}

long_dump_body() { printf '%0276470d\n' 0; }

grep() { /usr/bin/grep "$@"; }
sleep() { :; }
kill() { [ "$#" = 2 ] && [ "$1" = -0 ] && [ "$2" = "$!" ]; }
wait() { [ "$#" = 1 ] && [ "$1" = "$!" ]; }

dumpsys() {
    case "$1" in
        power)
            if [ "$scenario" = long-power ]; then long_dump_body; fi
            printf 'mWakefulness=Awake\n' ;;
        statusbar)
            if [ "$scenario" = suppressed ] || [ "$suppressed" = 1 ]; then
                printf 'mDisabled1=0x1 mDisabled2=0x0\n'
            else
                printf 'mDisabled1=0x0 mDisabled2=0x0\n'
            fi ;;
        activity)
            camera=false microphone=false
            [ "$scenario" != camera ] || camera=true
            [ "$scenario" != microphone ] || microphone=true
            printf '(camera) visible=%s\n(microphone) visible=%s\n' "$camera" "$microphone" ;;
        audio)
            case "$scenario" in long-audio|long-audio-playing) long_dump_body ;; esac
            case "$scenario" in
                audio-empty) return 0 ;;
                audio-error) printf 'Error: audio service unavailable\n' ;;
                audio-failure) printf 'PlaybackActivityMonitor dump time:\n'; return 1 ;;
                playing|long-audio-playing)
                    printf 'PlaybackActivityMonitor dump time:\n piid:1 state:started\n' ;;
                other-audio-header) printf 'Audio playback configurations:\n' ;;
                *) printf 'PlaybackActivityMonitor dump time:\n' ;;
            esac ;;
        *) return 99 ;;
    esac
}

pidof() {
    if [ "$scenario" = pid-changed ] && [ "$enabled" = 1 ]; then
        printf '234\n'
    else
        printf '123\n'
    fi
}

timeout() { shift; "$@"; }

cmd() {
    case "$*" in
        'overlay list --user 0 android')
            printf 'android\n[x] %s.other\n[ ] other.%s\n' "$overlay_id" "$overlay_id"
            [ "$scenario" != similar-only ] || return 0
            mark=' '
            [ "$enabled" = 0 ] || mark=x
            printf '[%s] %s\n' "$mark" "$overlay_id"
            if [ "$scenario" = duplicate ]; then printf '[%s] %s\n' "$mark" "$overlay_id"; fi ;;
        'overlay lookup --user 0 android android:dimen/status_bar_height_'*)
            if [ "$enabled" = 1 ]; then printf '0.0dip\n'; else printf '24.0dip\n'; fi ;;
        'statusbar send-disable-flag system-icons')
            suppressed=1
            printf 'suppress icons\n' ;;
        'statusbar send-disable-flag none')
            suppressed=0
            printf 'restore icons\n' ;;
        "overlay enable --user 0 $overlay_id")
            enabled=1
            printf 'enable overlay\n'
            [ "$scenario" != enable-failure ] ;;
        "overlay disable --user 0 $overlay_id")
            enabled=0
            printf 'disable overlay\n' ;;
        *) printf 'Unexpected cmd: %s\n' "$*" >&2; return 99 ;;
    esac
}
"""


@unittest.skipUnless(Path("/bin/bash").is_file(), "模擬シェルには /bin/bash が必要")
class ApplyScriptTests(unittest.TestCase):
    def assert_apply(self, scenario, code, actions):
        script, replacements = re.subn(r"(?m)^/system/bin/setsid .*$", ": &", height.APPLY_SCRIPT)
        self.assertEqual(replacements, 1)
        result = subprocess.run(
            ["/bin/bash", "--noprofile", "--norc", "-s", "--", scenario],
            input=FAKE_ANDROID + script, text=True, env={"LC_ALL": "C"},
            capture_output=True, timeout=5, check=False,
        )
        self.assertEqual(result.stderr, "")
        self.assertEqual(result.returncode, code)
        self.assertEqual(result.stdout.splitlines(), actions)

    def test_success_enables_only_target_and_restores_icons(self):
        for scenario in ("success", "other-audio-header"):
            with self.subTest(scenario=scenario):
                self.assert_apply(scenario, 0, ["suppress icons", "enable overlay", "restore icons"])

    def test_long_dumps_allow_apply_when_idle(self):
        for scenario in ("long-power", "long-audio"):
            with self.subTest(scenario=scenario):
                self.assert_apply(scenario, 0, ["suppress icons", "enable overlay", "restore icons"])

    def test_long_audio_dump_stops_before_any_changes_when_playing(self):
        self.assert_apply("long-audio-playing", 63, [])

    def test_guards_stop_before_any_changes(self):
        for scenario, code in (
            ("camera", 62), ("microphone", 62), ("playing", 63), ("audio-error", 63),
            ("audio-empty", 63), ("audio-failure", 63), ("suppressed", 61),
            ("similar-only", 66), ("duplicate", 66),
        ):
            with self.subTest(scenario=scenario):
                self.assert_apply(scenario, code, [])

    def test_apply_failure_restores_icons_and_disables_overlay(self):
        for scenario, code in (("enable-failure", 72), ("pid-changed", 74)):
            with self.subTest(scenario=scenario):
                self.assert_apply(scenario, code, ["suppress icons", "enable overlay", "restore icons",
                                                   "disable overlay"])
