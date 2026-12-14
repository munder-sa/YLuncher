package local.gt8d.ipv6guard;

import java.util.regex.Pattern;

/** Android-independent decisions for the fixed GT8D status bar height operation. */
final class HeightPolicy {
    static final int SKIP = 0, RUN = 1, REFUSE = 2;
    private static final String BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED";
    private static final String MARKER = "GT8D_HEIGHT_EXIT=";
    private static final Pattern APK = Pattern.compile(
            "/data/app/~~[A-Za-z0-9_-]{1,64}==/local\\.gt8d\\.ipv6guard-[A-Za-z0-9_-]{1,64}==/base\\.apk");
    private static final Pattern EXIT = Pattern.compile("GT8D_HEIGHT_EXIT=([0-9]{1,3})");

    static boolean supported(String device, String model, int sdk, boolean systemUser) {
        return "lito".equals(device) && "Lito for arm64".equals(model) && sdk == 35 && systemUser;
    }

    static int currentPixels(float defaultDp, float portraitDp, int defaultPixels, int portraitPixels) {
        if (defaultDp == 0f && portraitDp == 0f && defaultPixels == 0 && portraitPixels == 0) return 0;
        if (defaultDp == 24f && portraitDp == 24f && defaultPixels == 36 && portraitPixels == 36) return 36;
        return -1;
    }

    /** First-run IPv6 setting: an existing key is kept even when false; a new key starts only on this GT8D. */
    static boolean initialIpv6(boolean hasKey, boolean stored, boolean supported) {
        return hasKey ? stored : supported;
    }

    /** The boot job is registered only for a normal BOOT_COMPLETED and a saved ON wish. */
    static boolean scheduleBoot(String action, boolean heightEnabled) {
        return BOOT_COMPLETED.equals(action) && heightEnabled;
    }

    /** Checked at job start and again inside the lock, so a later OFF wins over an old job. */
    static boolean runBoot(boolean heightEnabled) {
        return heightEnabled;
    }

    /** The job callback thread owns updates. The worker only reads when ready to apply. */
    static final class BootRun {
        private volatile Object current;

        Object start(boolean heightEnabled) {
            Object run = runBoot(heightEnabled) ? new Object() : null;
            current = run;
            return run;
        }

        boolean canApply(Object run, boolean heightEnabled) {
            return runBoot(heightEnabled) && isCurrent(run);
        }

        void stop() {
            current = null;
        }

        boolean finish(Object run) {
            if (!isCurrent(run)) return false;
            current = null;
            return true;
        }

        private boolean isCurrent(Object run) {
            return run != null && current == run;
        }
    }

    /** wantZero: make the bar 0dp. Otherwise restore 36px. Unknown height is never applied automatically. */
    static int plan(boolean wantZero, int pixels) {
        if (wantZero) return pixels == 0 ? SKIP : pixels == 36 ? RUN : REFUSE;
        return pixels == 36 ? SKIP : RUN; // the device script re-verifies before restoring
    }

    static boolean validApk(String path) {
        return path != null && APK.matcher(path).matches();
    }

    /** The only command sent to adbd: run the bundled script in a child shell with one fixed argument. */
    static String command(String apk, String action) {
        if (!validApk(apk)) throw new IllegalArgumentException("apk");
        if (!"apply".equals(action) && !"restore".equals(action)) throw new IllegalArgumentException("action");
        return "apk='" + apk + "'; if s=$(unzip -p \"$apk\" assets/height-control.sh && echo .) && s=${s%.} "
                + "&& case \"$s\" in *[![:space:]]*) true ;; *) false ;; esac; then "
                + "CLASSPATH=\"$apk\" /system/bin/sh -c \"$s\" sh " + action + " </dev/null; else (exit 48); fi; "
                + "echo " + MARKER + "$?";
    }

    /** Exit value from exactly one marker line and nothing else; -1 for empty, cut off or unknown output. */
    static int exitCode(String output) {
        if (output == null) return -1;
        java.util.regex.Matcher m = EXIT.matcher(output.trim());
        if (!m.matches()) return -1;
        int code = Integer.parseInt(m.group(1));
        return code > 255 ? -1 : code;
    }

    static String message(int code) {
        switch (code) {
            case 40: return "高さの処理の引数を確認できません。";
            case 41: return "対象のGT8D（Android 15・ユーザー0）を確認できません。";
            case 42: return "自アプリの配置を確認できません。";
            case 43: return "適用前の登録状態と高さを確認できません。";
            case 44: return "高さの登録内容が想定と一致しません。";
            case 45: return "高さの登録に失敗しました。";
            case 46: return "高さを戻せませんでした。";
            case 47: case 48: return "同梱の高さ処理を読み込めません。";
            case 60: return "画面の点灯を確認できないため操作しませんでした。";
            case 61: return "ほかの一時抑制があるため操作しませんでした。";
            case 62: return "カメラまたはマイクが使用中か、使用状態を判別できないため操作しませんでした。";
            case 63: return "音声の再生中か、再生状態を判別できないため操作しませんでした。";
            case 64: return "一時抑制を解除する処理を起動できません。";
            case 65: return "SystemUIの状態を確認できません。";
            case 66: return "適用前の状態を確認できないため操作しませんでした。";
            case 70: return "高さの処理が中断されました。";
            case 71: return "アイコンの一時抑制に失敗しました。";
            case 72: return "高さの有効化に失敗しました。";
            case 73: return "アイコンの一時抑制の解除を確認できません。";
            case 74: return "適用後の状態を確認できません。";
            case 75: return "失敗後の復旧を確認できません。手動で再試行してください。";
            default: return code < 0 ? "高さの処理の応答を確認できません。現在の高さを確認してください。"
                    : "高さの処理に失敗しました（終了値 " + code + "）。";
        }
    }

    static String bootstrapFailure(String message) {
        String unavailable = "端末内のADB待受を起動できません";
        return unavailable.equals(message) ? unavailable
                : "高さの処理を準備できませんでした。端末の状態を確認してください。";
    }

    static String shellFailure(String message) {
        if (message != null) {
            switch (message) {
                case "ADB認証が必要なため接続できません": return "ADB認証が必要なため接続できません";
                case "ADB接続応答が不正です": return "ADB接続応答が不正です";
                case "ADBストリームが一致しません": return "ADBストリームが一致しません。現在の高さを確認してください。";
                case "ADB出力が大きすぎます": return "ADB出力が大きすぎます。現在の高さを確認してください。";
                case "ADBシェルを開始できません": return "ADBシェルを開始できません。現在の高さを確認してください。";
                case "ADB接続が途中で切断されました": return "ADB接続が途中で切断されました。現在の高さを確認してください。";
                case "予期しないADB応答です": return "予期しないADB応答です。現在の高さを確認してください。";
                case "ADBヘッダーが不正です": return "ADBヘッダーが不正です。現在の高さを確認してください。";
                case "ADBチェックサムが一致しません": return "ADBチェックサムが一致しません。現在の高さを確認してください。";
                default: break;
            }
        }
        return "高さの処理結果を確認できませんでした。現在の高さを確認してください。";
    }
}
