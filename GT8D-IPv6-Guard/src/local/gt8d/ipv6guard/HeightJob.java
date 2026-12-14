package local.gt8d.ipv6guard;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.os.Handler;
import android.os.Looper;

/** One-shot, non-persisted boot job (8013). Never asks for a reschedule. */
public final class HeightJob extends JobService {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final HeightPolicy.BootRun bootRun = new HeightPolicy.BootRun();

    @Override public boolean onStartJob(JobParameters parameters) {
        Object run = bootRun.start(HeightGuard.enabled(this));
        if (run == null) return false;
        new Thread(() -> {
            try {
                HeightGuard.runBoot(this, bootRun, run);
            } finally {
                main.post(() -> {
                    if (bootRun.finish(run)) jobFinished(parameters, false);
                });
            }
        }, "height-job").start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters parameters) {
        bootRun.stop();
        return false;
    }
}
