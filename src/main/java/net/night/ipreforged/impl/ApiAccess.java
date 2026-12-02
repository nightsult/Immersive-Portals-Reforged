package net.night.ipreforged.impl;

import net.night.ipreforged.api.ReforgedApi;
import net.night.ipreforged.api.annotation.Internal;

@Internal
public final class ApiAccess {

    private static volatile ReforgedApi instance;

    private ApiAccess() {
    }

    public static ReforgedApi instance() {
        ReforgedApi api = instance;
        if (api == null) {
            throw new IllegalStateException("Immersive Portals Reforged is not initialised yet");
        }
        return api;
    }

    public static void install(ReforgedApi api) {
        if (instance != null) {
            throw new IllegalStateException("API already installed");
        }
        instance = api;
    }
}
