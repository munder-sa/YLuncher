package local.gt8d.ipv6guard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, manifest = Config.NONE)
public class BootReceiverTest {
    private static final int RETRY_JOB_ID = 8011;
    private static final int PERIODIC_JOB_ID = 8012;
    private static final int HEIGHT_JOB_ID = 8013;

    private Context context;
    private SharedPreferences preferences;
    private JobScheduler jobs;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        assertEquals(35, Build.VERSION.SDK_INT);
        assertFalse("Tests require a device outside the GT8D target",
                "lito".equals(Build.DEVICE) && "Lito for arm64".equals(Build.MODEL));
        assertFalse(HeightGuard.supported(context));

        Context storage = context.createDeviceProtectedStorageContext();
        assertTrue(storage.isDeviceProtectedStorage());
        preferences = storage.getSharedPreferences("settings", Context.MODE_PRIVATE);
        assertTrue(preferences.edit().clear().commit());
        jobs = context.getSystemService(JobScheduler.class);
        assertNotNull(jobs);
        jobs.cancelAll();
    }

    @Test
    public void normalBootWithHeightOnSchedulesOneHeightJobEvenIfDeliveredTwice() {
        saveBootSettings(true);
        BootReceiver receiver = new BootReceiver();
        receiveWithIpv6Off(receiver, Intent.ACTION_BOOT_COMPLETED);
        assertOnlyHeightJob();

        receiveWithIpv6Off(receiver, Intent.ACTION_BOOT_COMPLETED);
        assertOnlyHeightJob();
    }

    @Test
    public void normalBootWithHeightOffSchedulesNoJobs() {
        assertNoJobsAfterBoot(Intent.ACTION_BOOT_COMPLETED, false);
    }

    @Test
    public void lockedBootWithHeightOnSchedulesNoJobs() {
        assertNoJobsAfterBoot(Intent.ACTION_LOCKED_BOOT_COMPLETED, true);
    }

    @Test
    public void packageReplacementWithHeightOnSchedulesNoJobs() {
        assertNoJobsAfterBoot(Intent.ACTION_MY_PACKAGE_REPLACED, true);
    }

    @Test
    public void togglingIpv6SchedulesAndCancelsIpv6JobsAndKeepsHeightJob() throws Exception {
        JobInfo height = scheduleHeightThroughBoot();

        Guard.setEnabled(context, true);
        assertTrue(Guard.enabled(context));
        assertNotNull(jobs.getPendingJob(PERIODIC_JOB_ID));
        assertNull(jobs.getPendingJob(RETRY_JOB_ID));
        assertHeightUnchanged(height);

        Guard.scheduleRetry(context);
        assertNotNull(jobs.getPendingJob(RETRY_JOB_ID));
        assertNotNull(jobs.getPendingJob(PERIODIC_JOB_ID));
        assertHeightUnchanged(height);

        Guard.setEnabled(context, false);
        assertEquals(Boolean.FALSE, preferences.getAll().get("enabled"));
        assertFalse(Guard.enabled(context));
        assertNull(jobs.getPendingJob(PERIODIC_JOB_ID));
        assertNull(jobs.getPendingJob(RETRY_JOB_ID));
        assertHeightUnchanged(height);
        assertOnlyHeightJob();
    }

    @Test
    public void heightOffOnUnsupportedDeviceSavesOffAndCancelsHeightJobAndKeepsIpv6()
            throws Exception {
        JobInfo height = scheduleHeightThroughBoot();
        Guard.setEnabled(context, true);
        Guard.scheduleRetry(context);
        JobInfo periodic = jobs.getPendingJob(PERIODIC_JOB_ID);
        JobInfo retry = jobs.getPendingJob(RETRY_JOB_ID);
        assertNotNull(periodic);
        assertNotNull(retry);
        assertTrue(Guard.enabled(context));
        assertHeightUnchanged(height);

        Exception rejection = assertThrows(Exception.class,
                () -> HeightGuard.setEnabled(context, false));

        assertEquals("この端末ではステータスバーの高さを操作できません。", rejection.getMessage());
        assertEquals(Boolean.FALSE, preferences.getAll().get("height_enabled"));
        assertFalse(HeightGuard.enabled(context));
        assertNull(jobs.getPendingJob(HEIGHT_JOB_ID));
        assertEquals(Boolean.TRUE, preferences.getAll().get("enabled"));
        assertTrue(Guard.enabled(context));
        assertEquals(periodic, jobs.getPendingJob(PERIODIC_JOB_ID));
        assertEquals(retry, jobs.getPendingJob(RETRY_JOB_ID));
        assertEquals(2, jobs.getAllPendingJobs().size());
    }

    @Test
    public void initializeKeepsLegacyIpv6Off() throws Exception {
        initializeFromLegacySettings(false);
        assertTrue(jobs.getAllPendingJobs().isEmpty());
    }

    @Test
    public void initializeKeepsLegacyIpv6On() throws Exception {
        initializeFromLegacySettings(true);
        assertNotNull(jobs.getPendingJob(PERIODIC_JOB_ID));
        assertEquals(1, jobs.getAllPendingJobs().size());
    }

    private void saveBootSettings(boolean heightEnabled) {
        assertTrue(preferences.edit()
                .putBoolean("enabled", false)
                .putBoolean("height_enabled", heightEnabled)
                .commit());
        assertEquals(heightEnabled, HeightGuard.enabled(context));
    }

    private void receiveWithIpv6Off(BootReceiver receiver, String action) {
        assertFalse(Guard.enabled(context));
        receiver.onReceive(context, new Intent(action));
    }

    private void assertNoJobsAfterBoot(String action, boolean heightEnabled) {
        saveBootSettings(heightEnabled);
        receiveWithIpv6Off(new BootReceiver(), action);
        assertTrue(jobs.getAllPendingJobs().isEmpty());
    }

    private JobInfo scheduleHeightThroughBoot() {
        saveBootSettings(true);
        receiveWithIpv6Off(new BootReceiver(), Intent.ACTION_BOOT_COMPLETED);
        return assertOnlyHeightJob();
    }

    private JobInfo assertOnlyHeightJob() {
        List<JobInfo> pending = jobs.getAllPendingJobs();
        assertEquals(1, pending.size());
        JobInfo height = pending.get(0);
        assertEquals(HEIGHT_JOB_ID, height.getId());
        assertEquals(new ComponentName(context, HeightJob.class), height.getService());
        assertFalse(height.isPersisted());
        assertFalse(height.isPeriodic());
        assertEquals(5_000L, height.getMinLatencyMillis());
        assertEquals(15_000L, height.getMaxExecutionDelayMillis());
        return height;
    }

    private void assertHeightUnchanged(JobInfo height) {
        assertEquals(Boolean.TRUE, preferences.getAll().get("height_enabled"));
        assertTrue(HeightGuard.enabled(context));
        assertEquals(height, jobs.getPendingJob(HEIGHT_JOB_ID));
    }

    private void initializeFromLegacySettings(boolean ipv6Enabled) throws Exception {
        assertTrue(preferences.edit()
                .putBoolean("enabled", ipv6Enabled)
                .putBoolean("height_enabled", true)
                .commit());
        assertFalse(preferences.contains("initialized"));

        Guard.initialize(context);

        assertEquals(Boolean.TRUE, preferences.getAll().get("initialized"));
        assertEquals(Boolean.valueOf(ipv6Enabled), preferences.getAll().get("enabled"));
        assertEquals(ipv6Enabled, Guard.enabled(context));
        assertEquals(Boolean.TRUE, preferences.getAll().get("height_enabled"));
        assertTrue(HeightGuard.enabled(context));
    }
}
