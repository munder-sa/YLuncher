package local.gt8d.ipv6guard;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.Resources;
import android.os.Build;
import android.os.Process;
import android.os.UserHandle;
import android.util.TypedValue;

final class HeightGuard {
    private static final int BOOT_JOB = 8013;

    static boolean enabled(Context context) {
        try {
            return readEnabled(context);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean readEnabled(Context context) {
        return Guard.preferences(context).getBoolean("height_enabled", false);
    }

    static boolean supported(Context context) {
        try {
            return HeightPolicy.supported(Build.DEVICE, Build.MODEL, Build.VERSION.SDK_INT,
                    Process.myUserHandle().equals(UserHandle.getUserHandleForUid(0)));
        } catch (RuntimeException e) {
            return false;
        }
    }

    static int currentPixels(Context context) {
        try {
            Resources resources = context.getResources();
            int defaultId = resources.getIdentifier("status_bar_height_default", "dimen", "android");
            int portraitId = resources.getIdentifier("status_bar_height_portrait", "dimen", "android");
            if (defaultId == 0 || portraitId == 0) return -1;
            TypedValue defaultHeight = new TypedValue();
            TypedValue portraitHeight = new TypedValue();
            resources.getValue(defaultId, defaultHeight, true);
            resources.getValue(portraitId, portraitHeight, true);
            if (!isDp(defaultHeight) || !isDp(portraitHeight)) return -1;
            return HeightPolicy.currentPixels(TypedValue.complexToFloat(defaultHeight.data),
                    TypedValue.complexToFloat(portraitHeight.data),
                    TypedValue.complexToDimensionPixelSize(defaultHeight.data, resources.getDisplayMetrics()),
                    TypedValue.complexToDimensionPixelSize(portraitHeight.data, resources.getDisplayMetrics()));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** Saves the wish first, then applies 0dp (ON) or restores 36px (OFF). A failure keeps the saved wish. */
    static String setEnabled(Context context, boolean on) throws Exception {
        synchronized (Guard.APPLY_LOCK) {
            boolean saved;
            try {
                saved = Guard.preferences(context).edit().putBoolean("height_enabled", on).commit();
            } catch (RuntimeException e) {
                throw new Exception("ステータスバーの設定を保存できません。");
            }
            if (!saved) {
                throw new Exception("ステータスバーの設定を保存できません。");
            }
            if (!on) {
                try {
                    context.getSystemService(JobScheduler.class).cancel(BOOT_JOB);
                } catch (RuntimeException e) {
                    throw new Exception("OFFは保存しましたが、起動時の適用予約を解除できませんでした。");
                }
            }
            return change(context, on);
        }
    }

    /** Manual retry: moves the real height to the saved wish (also restores when OFF but still 0dp). */
    static String applyCurrent(Context context) throws Exception {
        synchronized (Guard.APPLY_LOCK) {
            boolean on;
            try {
                on = readEnabled(context);
            } catch (RuntimeException e) {
                throw new Exception("保存したステータスバーの設定を読み取れませんでした。");
            }
            return change(context, on);
        }
    }

    static void scheduleBoot(Context context) {
        try {
            JobInfo job = new JobInfo.Builder(BOOT_JOB, new ComponentName(context, HeightJob.class))
                    .setMinimumLatency(5000).setOverrideDeadline(15000).setPersisted(false).build();
            int result = context.getSystemService(JobScheduler.class).schedule(job);
            Guard.log(context, result == JobScheduler.RESULT_SUCCESS
                    ? "起動時の高さ適用を予約しました。" : "起動時の高さ適用を予約できませんでした。");
        } catch (RuntimeException e) {
            Guard.log(context, "起動時の高さ適用を予約できませんでした。");
        }
    }

    /** Single attempt for the boot job; the saved wish is re-read inside the lock. Never retried. */
    static void runBoot(Context context, HeightPolicy.BootRun bootRun, Object run) {
        synchronized (Guard.APPLY_LOCK) {
            if (!bootRun.canApply(run, enabled(context))) return;
            try { Guard.log(context, "height boot: " + change(context, true)); }
            catch (HeightFailure e) { Guard.log(context, "height boot: " + e.getMessage()); }
        }
    }

    private static String change(Context context, boolean wantZero) throws HeightFailure {
        if (!supported(context)) throw new HeightFailure("この端末ではステータスバーの高さを操作できません。");
        int plan = HeightPolicy.plan(wantZero, currentPixels(context));
        if (plan == HeightPolicy.SKIP) return wantZero ? "すでに高さ0dpです。" : "すでに高さ36pxです。";
        if (plan == HeightPolicy.REFUSE) throw new HeightFailure("現在の高さを確認できないため、適用しません。");
        ApplicationInfo info;
        try {
            info = context.getApplicationInfo();
        } catch (RuntimeException e) {
            throw new HeightFailure("自アプリの配置を確認できません。");
        }
        if (info.splitSourceDirs != null && info.splitSourceDirs.length > 0) {
            throw new HeightFailure("自アプリの配置が単一のAPKではありません。");
        }
        String action = wantZero ? "apply" : "restore";
        String command;
        try { command = HeightPolicy.command(info.sourceDir, action); }
        catch (IllegalArgumentException e) { throw new HeightFailure("自アプリの配置を確認できません。"); }
        Bootstrap bootstrap;
        try {
            bootstrap = Bootstrap.begin(context);
        } catch (Exception e) {
            throw new HeightFailure(HeightPolicy.bootstrapFailure(e.getMessage()));
        }
        String output;
        try {
            try {
                output = LocalAdb.shellHeight(command);
            } finally {
                bootstrap.end(context);
            }
        } catch (Exception e) {
            throw new HeightFailure(HeightPolicy.shellFailure(e.getMessage()));
        }
        int code = HeightPolicy.exitCode(output);
        Guard.log(context, "height " + action + " exit=" + code);
        if (code != 0) throw new HeightFailure(HeightPolicy.message(code));
        return wantZero ? "ステータスバーの高さを0dpにしました。" : "ステータスバーの高さを36pxに戻しました。";
    }

    private static final class HeightFailure extends Exception {
        private static final long serialVersionUID = 1L;

        HeightFailure(String message) {
            super(message);
        }
    }

    private static boolean isDp(TypedValue value) {
        return value.type == TypedValue.TYPE_DIMENSION
                && (value.data & TypedValue.COMPLEX_UNIT_MASK) == TypedValue.COMPLEX_UNIT_DIP;
    }
}
