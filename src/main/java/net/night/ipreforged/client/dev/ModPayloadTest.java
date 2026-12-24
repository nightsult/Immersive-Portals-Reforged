package net.night.ipreforged.client.dev;

import net.minecraft.client.Minecraft;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteEntry;
import net.night.ipreforged.api.remote.RemoteSide;
import net.night.ipreforged.bridge.Convert;

/** Where a mod's packet about a block on the far side of a portal ends up. */
public final class ModPayloadTest {

    private static int arrived;

    private ModPayloadTest() {
    }

    @RemoteEntry(RemoteSide.CLIENT)
    public static void arrived(String dimension) {
        if (!DevSmokeTest.enabled()) {
            return;
        }
        arrived++;
        Minecraft mc = Minecraft.getInstance();
        String level = Convert.dimensionId(mc.level.dimension());
        String player = Convert.dimensionId(mc.player.level().dimension());
        Reforged.LOG.info("[devtest] {}mod packets: one about {} was applied to {} (player's level: {})",
            level.equals(dimension) && player.equals(dimension) ? "" : "FAILED: ", dimension, level, player);
    }

    static void finish() {
        if (arrived != 1) {
            Reforged.LOG.info("[devtest] FAILED: mod packets: expected 1 from the far side, got {}", arrived);
        }
    }
}
