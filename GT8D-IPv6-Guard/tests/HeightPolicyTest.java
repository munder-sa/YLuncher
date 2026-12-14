package local.gt8d.ipv6guard;

public final class HeightPolicyTest {
    private static int cases;

    public static void main(String[] args) {
        check("GT8D user 0", HeightPolicy.supported("lito", "Lito for arm64", 35, true));
        check("other device", !HeightPolicy.supported("other", "Lito for arm64", 35, true));
        check("other model", !HeightPolicy.supported("lito", "other", 35, true));
        check("other SDK", !HeightPolicy.supported("lito", "Lito for arm64", 34, true));
        check("other user", !HeightPolicy.supported("lito", "Lito for arm64", 35, false));
        check("missing device", !HeightPolicy.supported(null, null, 35, true));
        check("zero height", HeightPolicy.currentPixels(0, 0, 0, 0) == 0);
        check("restored height", HeightPolicy.currentPixels(24, 24, 36, 36) == 36);
        check("only default zero", HeightPolicy.currentPixels(0, 24, 0, 36) == -1);
        check("only portrait zero", HeightPolicy.currentPixels(24, 0, 36, 0) == -1);
        check("unexpected dp", HeightPolicy.currentPixels(25, 25, 36, 36) == -1);
        check("unexpected pixels", HeightPolicy.currentPixels(24, 24, 35, 36) == -1);
        check("unknown dp", HeightPolicy.currentPixels(Float.NaN, 24, 36, 36) == -1);
        // IPv6 first-run setting: legacy key kept (even false), new key only on the GT8D
        check("init keeps false", !HeightPolicy.initialIpv6(true, false, true));
        check("init keeps true on other device", HeightPolicy.initialIpv6(true, true, false));
        check("init new on GT8D", HeightPolicy.initialIpv6(false, false, true));
        check("init new on other device", !HeightPolicy.initialIpv6(false, false, false));
        // boot job: normal BOOT_COMPLETED only, regardless of IPv6; later OFF wins
        String boot = "android.intent.action.BOOT_COMPLETED";
        check("boot on", HeightPolicy.scheduleBoot(boot, true));
        check("boot off", !HeightPolicy.scheduleBoot(boot, false));
        check("locked boot", !HeightPolicy.scheduleBoot("android.intent.action.LOCKED_BOOT_COMPLETED", true));
        check("package replaced", !HeightPolicy.scheduleBoot("android.intent.action.MY_PACKAGE_REPLACED", true));
        check("null action", !HeightPolicy.scheduleBoot(null, true));
        check("job runs when on", HeightPolicy.runBoot(true));
        check("old job skipped after off", !HeightPolicy.runBoot(false));
        checkBootRuns();
        // plan: ON/OFF wish against actual height
        check("on at 36", HeightPolicy.plan(true, 36) == HeightPolicy.RUN);
        check("on at 0 no communication", HeightPolicy.plan(true, 0) == HeightPolicy.SKIP);
        check("on unknown refused", HeightPolicy.plan(true, -1) == HeightPolicy.REFUSE);
        check("off at 0 restores", HeightPolicy.plan(false, 0) == HeightPolicy.RUN);
        check("off at 36 no communication", HeightPolicy.plan(false, 36) == HeightPolicy.SKIP);
        check("off unknown manual restore", HeightPolicy.plan(false, -1) == HeightPolicy.RUN);
        // APK path and command
        String apk = "/data/app/~~aB3_-x9Q==/local.gt8d.ipv6guard-Zy_0-k==/base.apk";
        check("valid apk", HeightPolicy.validApk(apk));
        check("null apk", !HeightPolicy.validApk(null));
        check("other package", !HeightPolicy.validApk(apk.replace("ipv6guard", "other")));
        check("quote in path", !HeightPolicy.validApk(apk.replace("Zy_0", "Zy'0")));
        check("space in path", !HeightPolicy.validApk(apk.replace("Zy_0", "Zy 0")));
        check("traversal", !HeightPolicy.validApk(apk.replace("~~aB3_-x9Q==", "~~..")));
        check("other file", !HeightPolicy.validApk(apk.replace("base.apk", "split.apk")));
        check("extra suffix", !HeightPolicy.validApk(apk + ";id"));
        String apply = HeightPolicy.command(apk, "apply");
        check("apply command", apply.contains("sh -c \"$s\" sh apply </dev/null")
                && apply.contains("CLASSPATH=\"$apk\"") && apply.endsWith("echo GT8D_HEIGHT_EXIT=$?"));
        check("restore command", HeightPolicy.command(apk, "restore").contains("sh restore </dev/null"));
        check("bad action", throwsIllegal(apk, "status"));
        check("bad action text", throwsIllegal(apk, "apply; id"));
        check("bad apk command", throwsIllegal("/data/app/x/base.apk", "apply"));
        // responses
        check("exit 0", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=0\n") == 0);
        check("exit 63", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=63") == 63);
        check("empty", HeightPolicy.exitCode("") == -1);
        check("null output", HeightPolicy.exitCode(null) == -1);
        check("cut off", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=") == -1);
        check("extra text", HeightPolicy.exitCode("x\nGT8D_HEIGHT_EXIT=0\n") == -1);
        check("two markers", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=0\nGT8D_HEIGHT_EXIT=0") == -1);
        check("too large", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=999") == -1);
        check("negative", HeightPolicy.exitCode("GT8D_HEIGHT_EXIT=-1") == -1);
        check("unknown not success", !HeightPolicy.message(-1).isEmpty() && !HeightPolicy.message(99).isEmpty());
        check("playing message", HeightPolicy.message(63).contains("再生中"));
        check("no raw output", !HeightPolicy.message(99).contains("/data"));
        check("unknown camera or mic state", HeightPolicy.message(62).contains("使用状態を判別できない"));
        check("unknown playback state", HeightPolicy.message(63).contains("再生状態を判別できない"));
        check("unverified result asks to check height", HeightPolicy.message(-1).contains("現在の高さを確認"));
        checkFailureMessages();
        System.out.println("HeightPolicyTest: " + cases + " cases passed");
    }

    private static void checkBootRuns() {
        HeightPolicy.BootRun boot = new HeightPolicy.BootRun();
        check("no token when off at job start", boot.start(false) == null);
        check("missing token cannot finish", !boot.finish(null));
        Object stopped = boot.start(true);
        check("current job can apply on", boot.canApply(stopped, true));
        check("saved off blocks a current job", !boot.canApply(stopped, false));
        boot.stop();
        check("stopped job cannot apply when on", !boot.canApply(stopped, true));
        check("stopped job cannot finish", !boot.finish(stopped));

        Object replaced = boot.start(true);
        Object current = boot.start(true);
        check("replaced job cannot apply when on", !boot.canApply(replaced, true));
        check("replaced job cannot finish", !boot.finish(replaced));
        check("late completion leaves current job active", boot.canApply(current, true));
        check("current job can finish", boot.finish(current));
        check("current job cannot finish twice", !boot.finish(current));
        check("finished job cannot apply again", !boot.canApply(current, true));

        Object completing = boot.start(true);
        check("job was allowed to start before stop", boot.canApply(completing, true));
        boot.stop();
        Object next = boot.start(true);
        check("stopped completion cannot clear the next job", !boot.finish(completing));
        check("next job can finish", boot.finish(next));
    }

    private static void checkFailureMessages() {
        String unavailable = "端末内のADB待受を起動できません";
        check("fixed bootstrap message kept", HeightPolicy.bootstrapFailure(unavailable).equals(unavailable));
        check("bootstrap timeout hides the setting name",
                HeightPolicy.bootstrapFailure("起動設定の変更がタイムアウトしました: ctl.restart")
                        .equals("高さの処理を準備できませんでした。端末の状態を確認してください。"));
        String auth = "ADB認証が必要なため接続できません";
        check("fixed auth message kept", HeightPolicy.shellFailure(auth).equals(auth));
        check("untrusted suffix on a known message is discarded",
                HeightPolicy.shellFailure(auth + ": /data/raw-output")
                        .equals("高さの処理結果を確認できませんでした。現在の高さを確認してください。"));
        check("timeout asks to check height",
                HeightPolicy.shellFailure("Read timed out")
                        .equals("高さの処理結果を確認できませんでした。現在の高さを確認してください。"));
        check("null exception message asks to check height",
                HeightPolicy.shellFailure(null).contains("現在の高さを確認"));
    }

    private static boolean throwsIllegal(String apk, String action) {
        try { HeightPolicy.command(apk, action); return false; }
        catch (IllegalArgumentException expected) { return true; }
    }

    private static void check(String name, boolean passed) {
        if (!passed) throw new AssertionError(name);
        cases++;
    }
}
