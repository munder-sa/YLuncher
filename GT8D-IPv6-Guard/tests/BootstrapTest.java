package local.gt8d.ipv6guard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.provider.Settings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, manifest = Config.NONE)
public class BootstrapTest {
    private static final String WIFI_DEBUG_SETTING = "adb_wifi_enabled";

    private final List<String> events = new ArrayList<>();
    private Context context;
    private Context cleanupContext;
    private boolean failRead;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        cleanupContext = new ContextWrapper(context) {
            @Override
            public ContentResolver getContentResolver() {
                events.add("read");
                if (failRead) {
                    throw new SecurityException("settings unavailable");
                }
                return super.getContentResolver();
            }
        };
    }

    @Test
    public void offToOnRestartsAdbd() {
        assertChoice("0", "1", "restart");
    }

    @Test
    public void onToOffStopsAdbd() {
        assertChoice("1", "0", "stop");
    }

    @Test
    public void stayingOnRestartsAdbd() {
        assertChoice("1", "1", "restart");
    }

    @Test
    public void stayingOffStopsAdbd() {
        assertChoice("0", "0", "stop");
    }

    @Test
    public void failedClearStillReadsFinalChoiceAndRestartsAdbd() {
        setWifiDebug("0");

        end(true, () -> {
            setWifiDebug("1");
            throw new IOException("clear failed");
        });

        assertEquals(Arrays.asList("clear", "read", "restart"), events);
    }

    @Test
    public void missingChoiceStopsAdbd() {
        assertChoice("1", null, "stop");
    }

    @Test
    public void invalidChoiceStopsAdbd() {
        assertChoice("1", "invalid", "stop");
    }

    @Test
    public void failedReadStopsAdbd() {
        setWifiDebug("1");
        failRead = true;

        end(true, () -> {});

        assertEquals(Arrays.asList("clear", "read", "stop"), events);
    }

    @Test
    public void existingListenerIsLeftUntouched() {
        setWifiDebug("1");

        end(false, () -> {});

        assertTrue(events.isEmpty());
    }

    private void assertChoice(String initial, String last, String expectedAction) {
        setWifiDebug(initial);

        end(true, () -> setWifiDebug(last));

        assertEquals(Arrays.asList("clear", "read", expectedAction), events);
    }

    private void setWifiDebug(String value) {
        assertTrue(Settings.Global.putString(context.getContentResolver(), WIFI_DEBUG_SETTING, value));
    }

    private void end(boolean startedByUs, Bootstrap.CleanupAction afterClearAttempt) {
        Bootstrap.end(cleanupContext, startedByUs,
                () -> {
                    events.add("clear");
                    afterClearAttempt.run();
                },
                () -> events.add("restart"),
                () -> events.add("stop"));
    }
}
