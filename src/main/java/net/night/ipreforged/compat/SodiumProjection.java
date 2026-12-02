package net.night.ipreforged.compat;

import net.minecraft.client.renderer.GameRenderer;
import net.night.ipreforged.Reforged;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

public final class SodiumProjection {

    public record Saved(Matrix4f held, Matrix4f original) {
    }

    private static final MethodHandle GETTER = findGetter();
    private static boolean broken;

    private SodiumProjection() {
    }

    public static Saved apply(GameRenderer gameRenderer, Matrix4fc projection) {
        if (GETTER == null || broken) {
            return null;
        }
        try {
            Object held = GETTER.invoke(gameRenderer);
            if (held instanceof Matrix4f matrix) {
                Saved lent = new Saved(matrix, new Matrix4f(matrix));
                matrix.set(projection);
                return lent;
            }
            broken = true;
            Reforged.LOG.warn("Sodium's terrain projection cannot be lent ({}): portal views may show what stands behind their exit",
                held == null ? "none" : held.getClass().getName());
        } catch (Throwable t) {
            broken = true;
            Reforged.LOG.warn("Could not lend Sodium a portal view's projection: portal views may show what stands behind their exit", t);
        }
        return null;
    }

    public static void restore(Saved lent) {
        if (lent != null) {
            lent.held().set(lent.original());
        }
    }

    private static MethodHandle findGetter() {
        try {
            Method getter = GameRenderer.class.getMethod("sodium$getProjectionMatrix");
            MethodHandle handle = MethodHandles.publicLookup().unreflect(getter);
            Reforged.LOG.info("Sodium draws terrain with the projection it keeps in the game renderer: portal views lend it theirs");
            return handle;
        } catch (NoSuchMethodException | IllegalAccessException | SecurityException e) {
            return null;
        }
    }
}
