package net.night.ipreforged.compat;

import net.night.ipreforged.Reforged;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class FarsightCompat {

    private static final String MOD_CLASS = "com.farsight.FarsightMod";
    private static final boolean PRESENT = classExists(MOD_CLASS);

    private static Object config;
    private static Method commonConfig;
    private static Field preview;
    private static Field unloading;
    private static boolean previewFailed;
    private static boolean unloadingFailed;
    private static boolean announced;

    private FarsightCompat() {
    }

    public static void tick() {
        if (!PRESENT || previewFailed) {
            return;
        }
        try {
            if (preview == null) {
                ClassLoader loader = FarsightCompat.class.getClassLoader();
                config = Class.forName(MOD_CLASS, false, loader).getField("config").get(null);
                commonConfig = config.getClass().getMethod("getCommonConfig");
                preview = Class.forName("com.farsight.config.CommonConfiguration", false, loader).getField("enableChunkPreview");
            }
            Object common = commonConfig.invoke(config);
            if (preview.getBoolean(common)) {
                preview.setBoolean(common, false);
                if (!announced) {
                    announced = true;
                    Reforged.LOG.info("Turned off Farsight's chunk preview: it saves each chunk under the dimension being drawn"
                        + " at that moment, so on servers it put chunks seen through portals into the wrong dimension");
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            previewFailed = true;
            Reforged.LOG.warn("Could not turn off Farsight's chunk preview: on servers it can put chunks seen through portals"
                + " into the wrong dimension", e);
        }
    }

    public static boolean unloadDirectly(boolean direct) {
        if (!PRESENT || unloadingFailed) {
            return false;
        }
        try {
            if (unloading == null) {
                Field field = Class.forName("com.farsight.ClientChunkHandler", false, FarsightCompat.class.getClassLoader())
                    .getDeclaredField("unloading");
                field.setAccessible(true);
                unloading = field;
            }
            unloading.setBoolean(null, direct);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unloadingFailed = true;
            Reforged.LOG.warn("Could not reach Farsight's chunk unloading: chunks the server forgets in other dimensions"
                + " may stay loaded", e);
            return false;
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, FarsightCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
