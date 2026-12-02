package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.night.ipreforged.client.view.RemoteLevelManager;

public final class ClientRemoteViews {

    private ClientRemoteViews() {
    }

    public static void tick(Minecraft mc) {
        RemoteLevelManager.tick(mc);
    }

    public static boolean supported() {
        return true;
    }
}
