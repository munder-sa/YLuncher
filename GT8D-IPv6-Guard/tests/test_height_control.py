from pathlib import Path
import subprocess
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "assets" / "height-control.sh"
APK = "/data/app/~~Ab_1==/local.gt8d.ipv6guard-Cd-2==/base.apk"
OVERLAY = "com.android.shell:YLuncherTop446"
ASSET = "# mock apply asset\nexit 0\n\n"
VALID_DUMP = (
    "  mTargetPackageName.....: android\n"
    "  mIsFabricated..........: true\n"
    "    0x01050304 -> dimension 0x00000001 (dimen/status_bar_height_default)\n"
    "    0x01050306 -> dimension 0x00000001 (dimen/status_bar_height_portrait)\n"
)


FAKE_ANDROID = r"""
PATH=/dev/null
exec 3>&2
state_fixture=$START_STATE
trace() { builtin printf '%s\n' "$*" >&3; }

getprop() {
    trace "getprop $*"
    case "$*" in
        ro.product.device) printf '%s\n' "$DEVICE" ;;
        ro.product.model) printf '%s\n' "$MODEL" ;;
        ro.build.version.sdk) printf '%s\n' "$SDK" ;;
        *) return 99 ;;
    esac
    [ "$FAIL_COMMAND" != "getprop $*" ]
}

id() {
    trace "id $*"
    [ "$*" = -u ] || return 99
    printf '%s\n' "$MOCK_UID"
}

am() {
    trace "am $*"
    [ "$*" = get-current-user ] || return 99
    printf '%s\n' "$CURRENT_USER"
}

pm() {
    trace "pm $*"
    [ "$*" = 'path local.gt8d.ipv6guard' ] || return 99
    printf '%s' "$PM_OUTPUT"
    [ "$FAIL_COMMAND" != pm ]
}

grep() {
    [ "$#" = 2 ] && [ "$1" = -Eq ] || return 99
    local line
    IFS= read -r line || [ -n "$line" ] || return 1
    [[ $line =~ $2 ]]
}

cmd() {
    trace "cmd $*"
    local height=24.0dip
    [ "$state_fixture" != enabled ] || height=0.0dip
    case "$*" in
        'user list') printf '%s' "$USERS" ;;
        'overlay list --user 0 android')
            if [ "${LIST_OVERRIDE+x}" ]; then
                printf '%s' "$LIST_OVERRIDE"
            else
                printf 'android\n--- android.auto_generated_characteristics_rro\n'
                printf '[x] %s.other\n[ ] other.%s\n' "$OVERLAY_ID" "$OVERLAY_ID"
                case "$state_fixture" in
                    disabled) printf '[ ] %s\n' "$OVERLAY_ID" ;;
                    enabled) printf '[x] %s\n' "$OVERLAY_ID" ;;
                esac
            fi ;;
        'overlay lookup --user 0 android android:dimen/status_bar_height_default')
            printf '%s\n' "${DEFAULT_HEIGHT-$height}" ;;
        'overlay lookup --user 0 android android:dimen/status_bar_height_portrait')
            if [ "$state_fixture" = disabled ] && [ "$START_STATE" = enabled ]; then
                height=$RESTORED_PORTRAIT
            fi
            printf '%s\n' "${PORTRAIT_HEIGHT-$height}" ;;
        "overlay dump --user 0 $OVERLAY_ID") printf '%s' "$DUMP" ;;
        "overlay disable --user 0 $OVERLAY_ID")
            printf 'raw disable output\n'
            printf 'raw disable error\n' >&2
            state_fixture=$DISABLE_RESULT ;;
        *) return 99 ;;
    esac
    [ "$FAIL_COMMAND" != "$*" ]
}

app_process() {
    trace "app_process $CLASSPATH $*"
    [ "$CLASSPATH" = "$EXPECTED_APK" ] || return 99
    [ "$*" = '/system/bin Gt8dStatusHeight register0' ] || return 99
    [ "$state_fixture" = absent ] || return 99
    printf 'raw registration output\n'
    printf 'raw registration error\n' >&2
    state_fixture=$REGISTER_RESULT
    [ "$FAIL_COMMAND" != app_process ]
}

unzip() {
    trace "unzip $*"
    [ "$#" = 3 ] && [ "$1" = -p ] && [ "$2" = "$EXPECTED_APK" ] &&
        [ "$3" = assets/apply-height.sh ] || return 99
    if [ "$LONG_ASSET" = 1 ]; then printf '#%0276470d\n' 0; fi
    printf '%s' "$ASSET"
    printf 'raw unzip error\n' >&2
    [ "$FAIL_COMMAND" != unzip ]
}

child_shell() {
    trace "child_shell $*"
    [ "$#" = 1 ] && [ "$1" = -s ] || return 99
    local line script expected=$ASSET
    if [ "$LONG_ASSET" = 1 ]; then
        printf -v expected '#%0276470d\n%s' 0 "$ASSET"
    fi
    script=$(while IFS= read -r line; do
        printf '%s\n' "$line"
    done; printf '%s.' "$line")
    [ "$script" = "$expected." ] || return 98
    printf 'raw child output\n'
    printf 'raw child error\n' >&2
    return "$CHILD_EXIT"
}
"""


class HeightControlTests(unittest.TestCase):
    LIST = "cmd overlay list --user 0 android"
    DEFAULT = "cmd overlay lookup --user 0 android android:dimen/status_bar_height_default"
    PORTRAIT = "cmd overlay lookup --user 0 android android:dimen/status_bar_height_portrait"
    STATE = [LIST, DEFAULT, PORTRAIT]
    DUMP = f"cmd overlay dump --user 0 {OVERLAY}"
    REGISTER = f"app_process {APK} /system/bin Gt8dStatusHeight register0"
    DISABLE = f"cmd overlay disable --user 0 {OVERLAY}"
    UNZIP = f"unzip -p {APK} assets/apply-height.sh"
    CHILD = "child_shell -s"
    DEVICE = ["getprop ro.product.device", "getprop ro.product.model",
              "getprop ro.build.version.sdk", "id -u", "am get-current-user", "cmd user list"]
    GATES = [*DEVICE, "pm path local.gt8d.ipv6guard"]

    @classmethod
    def setUpClass(cls):
        script = SCRIPT.read_text(encoding="ascii")
        invocation = "| /system/bin/sh -s\n"
        if script.count(invocation) != 1:
            raise AssertionError("Expected one fixed Android child shell invocation")
        cls.script = FAKE_ANDROID + script.replace(invocation, "| child_shell -s\n")

    def invoke(self, args, code, calls, **fixture):
        env = {
            "LC_ALL": "C", "CLASSPATH": APK, "EXPECTED_APK": APK, "OVERLAY_ID": OVERLAY,
            "DEVICE": "lito", "MODEL": "Lito for arm64", "SDK": "35", "MOCK_UID": "0",
            "CURRENT_USER": "0", "USERS": "Users:\n\tUserInfo{0:Owner:c13} running\n",
            "PM_OUTPUT": f"package:{APK}\n", "START_STATE": "absent", "DUMP": VALID_DUMP,
            "REGISTER_RESULT": "disabled", "DISABLE_RESULT": "disabled", "RESTORED_PORTRAIT": "24.0dip",
            "ASSET": ASSET, "CHILD_EXIT": "0", "LONG_ASSET": "0", "FAIL_COMMAND": "",
        }
        env.update(fixture)
        if env["CLASSPATH"] is None:
            del env["CLASSPATH"]
        result = subprocess.run(
            ["/bin/bash", "--noprofile", "--norc", "-s", "--", *args],
            input=self.script, text=True, env=env, capture_output=True, timeout=5, check=False,
        )
        self.assertEqual(result.returncode, code, result.stderr)
        self.assertEqual(result.stdout, "")
        self.assertEqual(result.stderr.splitlines(), calls)

    def test_apply_from_each_state(self):
        for state, calls in (
            ("absent", [*self.STATE, self.REGISTER, *self.STATE, self.DUMP, self.UNZIP, self.CHILD]),
            ("disabled", [*self.STATE, self.DUMP, self.UNZIP, self.CHILD]),
            ("enabled", self.STATE),
        ):
            with self.subTest(state=state):
                self.invoke(("apply",), 0, [*self.GATES, *calls], START_STATE=state)

    def test_restore_from_each_state(self):
        for state, calls in (
            ("absent", self.STATE), ("disabled", self.STATE),
            ("enabled", [*self.STATE, self.DUMP, self.DISABLE, *self.STATE]),
        ):
            with self.subTest(state=state):
                self.invoke(("restore",), 0, [*self.GATES, *calls], START_STATE=state)

    def test_rejects_invalid_arguments_before_device_access(self):
        for args in ((), ("status",), ("apply", "restore"), ("",)):
            with self.subTest(args=args):
                self.invoke(args, 40, [])

    def test_rejects_invalid_device_or_users(self):
        for key, value, calls in (
            ("DEVICE", "other", 1), ("MODEL", "other", 2), ("SDK", "34", 3),
            ("MOCK_UID", "2000", 4), ("CURRENT_USER", "10", 5),
            ("USERS", "Users:\nUserInfo{10:Other:10}\n", 6),
            ("USERS", "Users:\nUserInfo{0:Owner:c13}\nUserInfo{10:Other:10}\n", 6),
            ("USERS", "Users:\nUserInfo{0:Owner:c13}\nUserInfo{0:Owner:c13}\n", 6),
            ("USERS", "Users:\nUserInfo{0:Owner:c13}\nError: extra output\n", 6),
            ("USERS", "Users:\n", 6),
            ("FAIL_COMMAND", "getprop ro.product.device", 1), ("FAIL_COMMAND", "user list", 6),
        ):
            with self.subTest(key=key, value=value):
                self.invoke(("restore",), 41, self.DEVICE[:calls], **{key: value})

    def test_rejects_noncanonical_classpath(self):
        for path in (None, "", f"{APK}:{APK}", f"{APK}\n", "/data/local/tmp/base.apk",
                     APK.replace("~~Ab_1==", ".."), APK.replace("~~Ab_1==", "extra/~~Ab_1=="),
                     APK.replace("base.apk", "split.apk"), APK.replace("ipv6guard", "ipv6guard.other"),
                     APK.replace("Cd-2==", "")):
            with self.subTest(path=path):
                self.invoke(("apply",), 42, self.DEVICE, CLASSPATH=path)

    def test_requires_complete_matching_pm_output(self):
        for output in ("", f"{APK}\n", f"package:{APK}.other\n", f"package:{APK}\n\n",
                       f"package:{APK}\npackage:{APK.replace('base.apk', 'split.apk')}\n"):
            with self.subTest(output=output):
                self.invoke(("apply",), 42, self.GATES, PM_OUTPUT=output)
        self.invoke(("apply",), 42, self.GATES, FAIL_COMMAND="pm")

    def test_rejects_unknown_duplicate_or_extra_target_listing(self):
        for listing in (
            "", f"[x] {OVERLAY}\n", f"android\n[?] {OVERLAY}\n",
            "android\n--- android.other\n", "android\n[x] other:name:more\n",
            f"android\n[x] {OVERLAY}\n[ ] {OVERLAY}\n",
            "android\n[x] android.other\n[ ] android.other\n",
            "android\n--- android.auto_generated_characteristics_rro\n"
            "[x] android.auto_generated_characteristics_rro\n",
            f"android\n[x] {OVERLAY}\ncom.android.systemui\n[x] other\n",
        ):
            with self.subTest(listing=listing):
                self.invoke(("apply",), 43, [*self.GATES, self.LIST], LIST_OVERRIDE=listing)

    def test_rejects_failed_list_or_lookup_and_inconsistent_heights(self):
        for key, value, calls in (
            ("FAIL_COMMAND", self.LIST.removeprefix("cmd "), [self.LIST]),
            ("FAIL_COMMAND", self.DEFAULT.removeprefix("cmd "), self.STATE[:2]),
            ("DEFAULT_HEIGHT", "24.0dip", self.STATE[:2]),
            ("PORTRAIT_HEIGHT", "24.0dip", self.STATE),
        ):
            with self.subTest(key=key, value=value):
                self.invoke(("restore",), 43, [*self.GATES, *calls], START_STATE="enabled",
                            **{key: value})

    def test_checks_dump_before_apply_or_disable(self):
        for action, state in (("apply", "disabled"), ("restore", "enabled")):
            for dump in (
                VALID_DUMP.replace(": android", ": com.android.systemui"),
                VALID_DUMP.replace("true", "false"),
                VALID_DUMP.replace("dimension", "integer", 1),
                VALID_DUMP.replace("0x00000001", "0x00001401", 1),
                VALID_DUMP.rsplit("\n", 2)[0] + "\n",
                VALID_DUMP + VALID_DUMP.splitlines()[0] + "\n",
                VALID_DUMP + VALID_DUMP.splitlines()[-1] + "\n",
                VALID_DUMP + "0x01050308 -> dimension 0x00000001 (dimen/other)\n",
            ):
                with self.subTest(action=action, dump=dump):
                    self.invoke((action,), 44, [*self.GATES, *self.STATE, self.DUMP],
                                START_STATE=state, DUMP=dump)
        self.invoke(("restore",), 44, [*self.GATES, *self.STATE, self.DUMP], START_STATE="enabled",
                    FAIL_COMMAND=self.DUMP.removeprefix("cmd "))

    def test_registration_failure_or_wrong_state_never_launches_asset(self):
        calls = [*self.GATES, *self.STATE, self.REGISTER]
        self.invoke(("apply",), 45, calls, FAIL_COMMAND="app_process")
        for state in ("absent", "enabled"):
            with self.subTest(state=state):
                self.invoke(("apply",), 45, [*calls, *self.STATE], REGISTER_RESULT=state)
        self.invoke(("apply",), 44, [*calls, *self.STATE, self.DUMP],
                    DUMP=VALID_DUMP.replace("0x00000001", "0x00001401", 1))

    def test_reports_disable_or_restore_verification_failure(self):
        calls = [*self.GATES, *self.STATE, self.DUMP, self.DISABLE]
        self.invoke(("restore",), 46, calls, START_STATE="enabled",
                    FAIL_COMMAND=self.DISABLE.removeprefix("cmd "))
        self.invoke(("restore",), 46, [*calls, *self.STATE], START_STATE="enabled",
                    DISABLE_RESULT="enabled")
        self.invoke(("restore",), 46, [*calls, *self.STATE], START_STATE="enabled",
                    RESTORED_PORTRAIT="0.0dip")

    def test_failed_or_empty_extraction_never_launches_partial_asset(self):
        calls = [*self.GATES, *self.STATE, self.DUMP, self.UNZIP]
        for fixture in ({"FAIL_COMMAND": "unzip"}, {"ASSET": ""}, {"ASSET": "\n\t\n"}):
            with self.subTest(fixture=fixture):
                self.invoke(("apply",), 47, calls, START_STATE="disabled", **fixture)

    def test_preserves_child_exit_and_passes_long_asset_on_stdin(self):
        calls = [*self.GATES, *self.STATE, self.DUMP, self.UNZIP, self.CHILD]
        for code in (0, 60, 61, 62, 63, 64, 65, 66, 70, 71, 72, 73, 74, 75):
            with self.subTest(code=code):
                self.invoke(("apply",), code, calls, START_STATE="disabled", CHILD_EXIT=str(code))
        self.invoke(("apply",), 0, calls, START_STATE="disabled", ASSET="exit 0")
        self.invoke(("apply",), 74, calls, START_STATE="disabled", CHILD_EXIT="74", LONG_ASSET="1")
