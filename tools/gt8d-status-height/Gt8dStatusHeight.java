import android.content.om.FabricatedOverlay;
import android.content.om.OverlayIdentifier;
import android.content.om.OverlayInfo;
import android.content.om.OverlayManagerTransaction;
import android.os.Build;
import android.os.IBinder;
import android.os.Process;
import android.util.TypedValue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

public final class Gt8dStatusHeight {
    private static final String OWNER = "com.android.shell";
    private static final String NAME = "YLuncherTop446";
    private static final String TARGET = "android";
    private static final int USER_ID = 0;
    private static final String[] HEIGHT_RESOURCES = {
        "android:dimen/status_bar_height_default",
        "android:dimen/status_bar_height_portrait"
    };

    private Gt8dStatusHeight() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (InvocationTargetException failure) {
            System.err.println("Overlay API call failed");
            failure.getTargetException().printStackTrace(System.err);
            System.exit(1);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            failure.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void run(String[] args) throws ReflectiveOperationException {
        if (Build.VERSION.SDK_INT != 35 || Process.myUid() != 0) {
            throw new IllegalStateException("Requires Android SDK 35 and an existing UID of 0");
        }
        if (args.length != 1) {
            throw usage();
        }
        String command = args[0];
        boolean inspect = "inspect".equals(command);
        boolean unregister = "unregister".equals(command);
        if (!inspect && !unregister && !"register20".equals(command) && !"register0".equals(command)) {
            throw usage();
        }

        FabricatedOverlay overlay = new FabricatedOverlay(NAME, TARGET);
        FabricatedOverlay.class.getMethod("setOwningPackage", String.class).invoke(overlay, OWNER);
        OverlayIdentifier id = overlay.getIdentifier();
        if (id == null || !(OWNER + ":" + NAME).equals(id.toString())) {
            throw new IllegalStateException("Unexpected fabricated overlay identifier " + id);
        }

        IBinder binder = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "overlay");
        if (binder == null) {
            throw new IllegalStateException("Overlay service is unavailable");
        }
        Class<?> managerClass = Class.forName("android.content.om.IOverlayManager");
        Object manager = Class.forName("android.content.om.IOverlayManager$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
        Method query = managerClass.getMethod("getOverlayInfoByIdentifier", OverlayIdentifier.class,
                int.class);
        Field fabricated = OverlayInfo.class.getField("isFabricated");
        Field state = OverlayInfo.class.getField("state");
        OverlayInfo before = (OverlayInfo) query.invoke(manager, id, USER_ID);
        System.out.println((inspect ? "inspect " : "before ") + describe(id, before, fabricated, state));
        if (inspect) {
            return;
        }

        int disabled = OverlayInfo.class.getField("STATE_DISABLED").getInt(null);
        if (unregister) {
            requireDisabled(id, before, fabricated, state, disabled, "Unregister refused");
        } else if (before != null) {
            throw new IllegalStateException("Registration refused because " + id + " already exists");
        }

        Class<?> builderClass = Class.forName("android.content.om.OverlayManagerTransaction$Builder");
        Object builder = builderClass.getConstructor().newInstance();
        if (unregister) {
            builderClass.getMethod("unregisterFabricatedOverlay", OverlayIdentifier.class)
                    .invoke(builder, id);
        } else {
            setHeight(overlay, "register20".equals(command) ? 20 : 0);
            builderClass.getMethod("registerFabricatedOverlay", FabricatedOverlay.class)
                    .invoke(builder, overlay);
        }
        OverlayManagerTransaction transaction = (OverlayManagerTransaction) builderClass
                .getMethod("build").invoke(builder);
        managerClass.getMethod("commit", OverlayManagerTransaction.class).invoke(manager, transaction);

        OverlayInfo after = (OverlayInfo) query.invoke(manager, id, USER_ID);
        System.out.println("after " + describe(id, after, fabricated, state));
        if (unregister) {
            if (after != null) {
                throw new IllegalStateException("Unregister verification failed because " + id + " still exists");
            }
        } else {
            requireDisabled(id, after, fabricated, state, disabled, "Registration verification failed");
        }
    }

    private static void setHeight(FabricatedOverlay overlay, int dp) throws ReflectiveOperationException {
        Field internalField = FabricatedOverlay.class.getDeclaredField("mOverlay");
        internalField.setAccessible(true);
        Class<?> internalClass = Class.forName("android.os.FabricatedOverlayInternal");
        Object internal = internalClass.cast(internalField.get(overlay));
        @SuppressWarnings("unchecked")
        List<Object> entries = (List<Object>) internalClass.getField("entries").get(internal);
        if (entries == null || !entries.isEmpty()) {
            throw new IllegalStateException("Expected an empty fabricated overlay entries list");
        }

        Class<?> entryClass = Class.forName("android.os.FabricatedOverlayInternalEntry");
        Field resourceName = entryClass.getField("resourceName");
        Field dataType = entryClass.getField("dataType");
        Field data = entryClass.getField("data");
        int encoded = (dp << TypedValue.COMPLEX_MANTISSA_SHIFT) | TypedValue.COMPLEX_UNIT_DIP;
        for (String resource : HEIGHT_RESOURCES) {
            Object entry = entryClass.getConstructor().newInstance();
            resourceName.set(entry, resource);
            dataType.setInt(entry, TypedValue.TYPE_DIMENSION);
            data.setInt(entry, encoded);
            entries.add(entry);
            System.out.println(resource + " " + dp + "dp type=" + TypedValue.TYPE_DIMENSION
                    + " data=0x" + Integer.toHexString(encoded));
        }
    }

    private static void requireDisabled(OverlayIdentifier id, OverlayInfo info, Field fabricated,
            Field state, int disabled, String failure) throws IllegalAccessException {
        if (info == null || !id.equals(info.getOverlayIdentifier())
                || !TARGET.equals(info.getTargetPackageName()) || !fabricated.getBoolean(info)
                || state.getInt(info) != disabled) {
            throw new IllegalStateException(failure + ". Expected " + id + " targeting " + TARGET
                    + " with isFabricated=true and STATE_DISABLED (" + disabled + ")");
        }
    }

    private static String describe(OverlayIdentifier id, OverlayInfo info, Field fabricated, Field state)
            throws IllegalAccessException {
        if (info == null) {
            return "user=" + USER_ID + " id=" + id + " absent";
        }
        return "user=" + USER_ID + " id=" + info.getOverlayIdentifier()
                + " target=" + info.getTargetPackageName() + " isFabricated=" + fabricated.getBoolean(info)
                + " state=" + state.getInt(info);
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException("Usage: Gt8dStatusHeight inspect|register20|register0|unregister");
    }
}
