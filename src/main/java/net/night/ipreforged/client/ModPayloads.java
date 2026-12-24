package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.night.ipreforged.mixin.EntityInvoker;

/** Applies a packet of another mod to the level it is about instead of the one the player stands in. */
public final class ModPayloads {

    private static boolean handling;

    private ModPayloads() {
    }

    /** Runs inside a {@link LevelScope}: mods ask either the game or the player for the level. */
    public static void handle(Minecraft mc, Runnable work) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        Level own = player == null ? null : player.level();
        boolean elsewhere = own != null && level != null && own != level;
        boolean before = handling;
        handling = true;
        if (elsewhere) {
            ((EntityInvoker) player).ipreforged$setLevel(level);
        }
        try {
            work.run();
        } finally {
            handling = before;
            if (elsewhere && player.level() == level) {
                ((EntityInvoker) player).ipreforged$setLevel(own);
            }
        }
    }

    /** While true, what a handler schedules for the client thread runs at once, before the scope is left. */
    public static boolean runTasksNow(Object loop) {
        return handling && loop instanceof Minecraft mc && mc.isSameThread();
    }
}
