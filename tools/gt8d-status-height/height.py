"""GT8Dのステータスバーの高さを手動で照会・復旧する。"""

import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys


OVERLAY = "com.android.shell:YLuncherTop446"
DIMENSIONS = ("status_bar_height_default", "status_bar_height_portrait")
DEX_NAME = "Gt8dStatusHeight.dex"
DEX_SHA256 = "f1f9fa5683d7d0c4cff6f8d30e7d5f743c82c459f77910adc2effbc3b88b7103"
DEX_PATH = Path(__file__).resolve().with_name(DEX_NAME)
IDMAP = {
    "0x01050304 -> dimension 0x00000001 (dimen/status_bar_height_default)",
    "0x01050306 -> dimension 0x00000001 (dimen/status_bar_height_portrait)",
}
HEIGHTS = {"未登録": "24.0dip", "無効": "24.0dip", "有効": "0.0dip"}
OVERLAY_ROW = re.compile(r"(\[x\]|\[ \]) ([A-Za-z0-9_.]+(?::[A-Za-z0-9_.]+)?)")
APPLY_EXIT_REASONS = {
    60: "画面の点灯を確認できません。",
    61: "ほかの一時抑制があるか、抑制状態を確認できません。",
    62: "カメラまたはマイクが使用中か、使用状態を確認できません。",
    63: "音声が再生中か、音声の使用状態を確認できません。",
    64: "一時抑制を解除する処理の起動を確認できません。",
    65: "SystemUIのPIDを確認できません。",
    66: "適用前の登録状態と高さを確認できません。",
    71: "アイコンの一時抑制に失敗しました。",
    72: "高さの有効化に失敗しました。",
    73: "アイコンの一時抑制の解除を確認できません。",
    74: "適用後の登録状態・高さ・抑制状態、またはSystemUIのPIDの維持を確認できません。",
    75: "失敗後の一時抑制または高さの復旧を確認できません。",
}


class HeightError(Exception):
    pass


class Adb:
    def __init__(self, executable):
        self.executable = executable
        self.serial = None

    def run(self, *args, label, script="", timeout=15, exit_reasons=None):
        command = [str(self.executable)]
        if self.serial is not None:
            command.extend(("-s", self.serial))
        command.extend(args)
        try:
            result = subprocess.run(
                command, input=script.encode("ascii"), capture_output=True,
                check=False, timeout=timeout,
            )
        except subprocess.TimeoutExpired:
            raise HeightError(f"{label}が時間内に終わりませんでした。") from None
        except OSError:
            raise HeightError(f"{label}でADBを起動できませんでした。") from None
        if result.returncode:
            reason = exit_reasons.get(result.returncode, "") if exit_reasons else ""
            raise HeightError(f"{label}に失敗しました（終了値 {result.returncode}）。{reason}")
        return result.stdout.decode("utf-8", errors="replace")

    def shell(self, *args, label):
        return self.run("shell", *args, label=label).strip()

    def select_device(self):
        lines = [line.strip() for line in self.run("devices", label="端末一覧の取得").splitlines()
                 if line.strip()]
        if not lines or lines[0] != "List of devices attached":
            raise HeightError("ADBの端末一覧を確認できませんでした。")
        if len(lines) != 2 or len(lines[1].split()) != 2:
            raise HeightError("接続済みの端末を1台だけにしてください。")
        serial, state = lines[1].split()
        if state != "device":
            raise HeightError("端末のADB接続が利用できません。")
        self.serial = serial


def check_device(adb):
    for key, expected in (
        ("ro.product.device", "lito"),
        ("ro.product.model", "Lito for arm64"),
        ("ro.build.version.sdk", "35"),
    ):
        if adb.shell("getprop", key, label="端末情報の取得") != expected:
            raise HeightError("対象のGT8D（Android 15）を確認できませんでした。")
    if adb.shell("id", "-u", label="ADBの実行ユーザーの取得") != "0":
        raise HeightError("ADBの実行ユーザーがUID 0ではありません。")
    if adb.shell("am", "get-current-user", label="現在のユーザーの取得") != "0":
        raise HeightError("現在のAndroidユーザーが0ではありません。")
    lines = adb.shell("cmd", "user", "list", label="Androidユーザー一覧の取得").splitlines()
    entries = [line.strip() for line in lines if "UserInfo" in line]
    if len(entries) != 1 or not re.fullmatch(r"UserInfo\{0:[^{}]+\}(?:\s+running)?", entries[0]):
        raise HeightError("Androidユーザーが0の1件だけであることを確認できませんでした。")


def read_state(adb):
    lines = adb.shell("cmd", "overlay", "list", "--user", "0", "android",
                      label="登録一覧の取得").splitlines()
    if not lines or lines[0] != "android":
        raise HeightError("高さの登録状態を確認できませんでした。")
    seen = set()
    state = "未登録"
    for line in lines[1:]:
        if line == "--- android.auto_generated_characteristics_rro":
            mark, overlay_id = "---", "android.auto_generated_characteristics_rro"
        else:
            entry = OVERLAY_ROW.fullmatch(line)
            if entry is None:
                raise HeightError("高さの登録状態を確認できませんでした。")
            mark, overlay_id = entry.groups()
        if overlay_id in seen:
            raise HeightError("高さの登録一覧に同じIDが複数あります。")
        seen.add(overlay_id)
        if overlay_id == OVERLAY:
            state = "有効" if mark == "[x]" else "無効"

    heights = [adb.shell("cmd", "overlay", "lookup", "--user", "0", "android",
                         f"android:dimen/{name}", label="高さの取得") for name in DIMENSIONS]
    if heights != [HEIGHTS[state], HEIGHTS[state]]:
        raise HeightError("登録状態と2件の高さが一致しません。")
    return state


def check_overlay(adb):
    lines = adb.shell("cmd", "overlay", "dump", "--user", "0", OVERLAY,
                      label="高さの登録内容の取得").splitlines()
    for field, expected in (("mTargetPackageName", "android"), ("mIsFabricated", "true")):
        values = [line.partition(":")[2].strip() for line in lines
                  if re.match(rf"\s*{field}\b", line)]
        if values != [expected]:
            raise HeightError("高さの登録内容が一致しません。")
    entries = [line.strip() for line in lines if "->" in line]
    if len(entries) != len(IDMAP) or set(entries) != IDMAP:
        raise HeightError("高さのIDMAPが一致しません。")


def register_overlay(adb, dex_path):
    try:
        digest = hashlib.sha256(dex_path.read_bytes()).hexdigest()
    except OSError:
        raise HeightError("同梱のDEXを読み込めませんでした。") from None
    if digest != DEX_SHA256:
        raise HeightError("PC側のDEXのSHA-256が一致しません。")

    directory = adb.shell("mktemp", "-d", "/data/local/tmp/ylheight.XXXXXXXX",
                          label="端末の一時ディレクトリの作成")
    if not re.fullmatch(r"/data/local/tmp/ylheight\.[A-Za-z0-9]{8}", directory):
        raise HeightError("端末の一時ディレクトリのパスを確認できませんでした。")
    remote = f"{directory}/{DEX_NAME}"
    try:
        adb.run("push", str(dex_path), remote, label="DEXの転送")
        checksum = adb.shell("sha256sum", remote, label="端末側のDEXの照合")
        if checksum.split() != [DEX_SHA256, remote]:
            raise HeightError("端末側のDEXのSHA-256が一致しません。")
        adb.shell("chmod", "0444", remote, label="端末側のDEXの読み取り専用化")
        adb.shell(f"CLASSPATH={remote}", "app_process", "/system/bin", "Gt8dStatusHeight",
                  "register0", label="高さの無効登録")
        if read_state(adb) != "無効":
            raise HeightError("高さが無効状態で登録されていません。")
    finally:
        adb.shell(f'rm -f {remote}; rc=$?; rmdir {directory} || exit 1; exit "$rc"',
                  label="端末側の一時ファイルとディレクトリの片付け")


APPLY_SCRIPT = r"""
overlay='@OVERLAY@'

flags_clear() {
    flags=$(dumpsys statusbar) || return 1
    flags=$(grep -oE 'mDisabled[12]=[^[:space:]]+' <<< "$flags") || return 1
    grep -qx 'mDisabled1=0x0' <<< "$flags" || return 1
    grep -qx 'mDisabled2=0x0' <<< "$flags" || return 1
    grep -qvxE 'mDisabled[12]=0x0' <<< "$flags"
    [ "$?" -eq 1 ]
}

heights_are() {
    for name in @DIMENSIONS@; do
        value=$(cmd overlay lookup --user 0 android "android:dimen/$name") || return 1
        [ "$value" = "$1" ] || return 1
    done
}

overlay_is() {
    listed=$(cmd overlay list --user 0 android) || return 1
    entry=$(while IFS= read -r line; do
        case "$line" in
            *" $overlay") printf '%s\n' "$line" ;;
        esac
    done <<< "$listed")
    [ "$entry" = "$1 $overlay" ]
}

power=$(dumpsys power) || exit 60
grep -qE '^[[:space:]]*mWakefulness=Awake[[:space:]]*$' <<< "$power" || exit 60
flags_clear || exit 61
privacy=$(dumpsys activity service com.android.systemui/.SystemUIService StatusBarIconControllerImpl) || exit 62
hidden=$(grep -Ec '\((camera|microphone)\).*visible=false' <<< "$privacy") || exit 62
[ "$hidden" = 2 ] || exit 62
for icon in camera microphone; do
    grep -Eq "\($icon\).*visible=false" <<< "$privacy" || exit 62
done
grep -Eq '\((camera|microphone)\).*visible=true' <<< "$privacy"
[ "$?" -eq 1 ] || exit 62
audio=$(dumpsys audio) || exit 63
grep -qE 'PlaybackActivityMonitor|Audio playback configurations' <<< "$audio" || exit 63
playing=$(grep -Ec ' piid:.*state:started' <<< "$audio")
grep_status=$?
[ "$grep_status" -eq 1 ] && [ "$playing" = 0 ] || exit 63
pid=$(pidof com.android.systemui) || exit 65
case "$pid" in ''|*[!0-9]*) exit 65 ;; esac
overlay_is '[ ]' && heights_are 24.0dip || exit 66
flags_clear || exit 61

icons=0
enable=0
watch=
cleanup() {
    rc=$?
    trap - EXIT
    trap '' HUP INT TERM PIPE
    if [ "$icons" -eq 1 ]; then
        timeout 4 cmd statusbar send-disable-flag none || rc=75
    fi
    if [ "$enable" -eq 1 ]; then
        timeout 5 cmd overlay disable --user 0 "$overlay" || rc=75
    fi
    if [ -n "$watch" ]; then
        wait "$watch" || rc=75
    fi
    exit "$rc"
}
trap cleanup EXIT
trap 'exit 70' HUP INT TERM PIPE

/system/bin/setsid /system/bin/nohup /system/bin/sh -c 'trap "" HUP PIPE; sleep 9; for n in 1 2 3; do timeout 4 cmd statusbar send-disable-flag none && exit 0; sleep 1; done; exit 9' </dev/null >/dev/null 2>&1 &
watch=$!
sleep .25 || exit 64
kill -0 "$watch" || exit 64

icons=1
timeout 4 cmd statusbar send-disable-flag system-icons || exit 71
sleep 1 || exit 71
enable=1
timeout 5 cmd overlay enable --user 0 "$overlay" || exit 72
sleep 3 || exit 72
timeout 4 cmd statusbar send-disable-flag none || exit 73
icons=0
wait "$watch" || exit 73
watch=

overlay_is '[x]' && heights_are 0.0dip && flags_clear || exit 74
after_pid=$(pidof com.android.systemui) || exit 74
[ "$after_pid" = "$pid" ] || exit 74
enable=0
""".lstrip().replace("@OVERLAY@", OVERLAY).replace("@DIMENSIONS@", " ".join(DIMENSIONS))


def change_height(adb, action, dex_path):
    state = read_state(adb)
    if action == "status":
        return f"高さ {HEIGHTS[state]}（{state}）"
    if action == "restore":
        if state != "有効":
            return f"高さは復旧済みです（{state}、24dp / 36px）。"
        check_overlay(adb)
        adb.shell("cmd", "overlay", "disable", "--user", "0", OVERLAY, label="高さの無効化")
        if read_state(adb) != "無効":
            raise HeightError("無効化後の高さを確認できませんでした。")
        return "高さを24dp（36px）に戻しました。"
    if state == "有効":
        return "高さは適用済みです（0dp / 0px）。"
    if state == "未登録":
        register_overlay(adb, dex_path)
    check_overlay(adb)
    adb.run("shell", "-T", "sh", script=APPLY_SCRIPT, timeout=75, label="高さの適用と確認",
            exit_reasons=APPLY_EXIT_REASONS)
    return "高さを0dp（0px）にしました。"


def main(argv=None):
    if argv is None:
        argv = sys.argv[1:]
    if argv and (len(argv) != 1 or argv[0] not in ("status", "restore", "apply")):
        print("引数は status、restore、apply のいずれかです。", file=sys.stderr)
        return 2

    try:
        local_app_data = Path(os.environ.get("LOCALAPPDATA", ""))
        if not local_app_data.is_absolute():
            raise HeightError("LOCALAPPDATAの絶対パスを確認できませんでした。")
        adb = Adb(local_app_data / "Android" / "Sdk" / "platform-tools" / "adb.exe")
        adb.select_device()
        check_device(adb)
        print(change_height(adb, argv[0] if argv else "status", DEX_PATH))
    except HeightError as error:
        while isinstance(error, HeightError):
            print(error, file=sys.stderr)
            error = error.__context__
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
