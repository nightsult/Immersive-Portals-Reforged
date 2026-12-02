package net.night.ipreforged.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;

public final class Platforms {

    private static volatile Platform instance;

    private Platforms() {
    }

    public static Platform get() {
        Platform p = instance;
        if (p == null) {
            synchronized (Platforms.class) {
                p = instance;
                if (p == null) {
                    p = create();
                    instance = p;
                }
            }
        }
        return p;
    }

    @ExpectPlatform
    static Platform create() {
        throw new AssertionError("platform implementation missing");
    }
}
