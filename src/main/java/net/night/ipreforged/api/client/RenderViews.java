package net.night.ipreforged.api.client;

import net.night.ipreforged.api.annotation.Internal;
import net.night.ipreforged.api.annotation.Stable;

import java.util.ArrayDeque;

@Stable
public final class RenderViews {

    private static final ArrayDeque<ViewInfo> STACK = new ArrayDeque<>();

    private RenderViews() {
    }

    public static boolean isRenderingPortalView() {
        return !STACK.isEmpty();
    }

    public static ViewInfo current() {
        return STACK.peek();
    }

    public static int depth() {
        return STACK.size();
    }

    @Internal
    public static void enter(ViewInfo view) {
        STACK.push(view);
    }

    @Internal
    public static void exit() {
        if (STACK.isEmpty()) {
            throw new IllegalStateException("unbalanced portal view exit");
        }
        STACK.pop();
    }
}
