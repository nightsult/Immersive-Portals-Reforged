package net.night.ipreforged.compat;

import net.night.ipreforged.Reforged;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class IrisCompat {

    private static final MethodHandle PACK_IN_USE = findPackInUse();
    private static boolean broken;

    private IrisCompat() {
    }

    public static boolean shaderPackInUse() {
        if (PACK_IN_USE == null || broken) {
            return false;
        }
        try {
            return (boolean) PACK_IN_USE.invoke();
        } catch (Throwable t) {
            broken = true;
            Reforged.LOG.warn("Could not ask Iris whether a shader pack is on: portal views may not show the other side with shaders", t);
            return false;
        }
    }

    private static MethodHandle findPackInUse() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", false, IrisCompat.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
            return lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        } catch (Throwable t) {
            Reforged.LOG.warn("Iris is installed but its API could not be reached: portal views may not show the other side with shaders", t);
            return null;
        }
    }
}
