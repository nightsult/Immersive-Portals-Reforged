package net.night.ipreforged.platform.neoforge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.night.ipreforged.platform.Platform;

import java.nio.file.Path;

import net.neoforged.neoforge.event.EventHooks;

public final class PlatformsImpl {

    private static volatile Dist dist = Dist.CLIENT;

    private PlatformsImpl() {
    }

    public static void bootstrap(Dist physicalSide) {
        dist = physicalSide;
    }

    public static Platform create() {
        return new NeoForgePlatform();
    }

    private static final class NeoForgePlatform implements Platform {
        @Override
        public String loaderId() {
            return "neoforge";
        }

        @Override
        public boolean isModLoaded(String modId) {
            ModList list = ModList.get();
            return list != null && list.isLoaded(modId);
        }

        @Override
        public boolean isClientDist() {
            return dist.isClient();
        }

        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public boolean clientHasMod(ServerPlayer player) {
            return true;
        }

        @Override
        public void onPlayerChangedLevel(ServerPlayer player, ServerLevel from, ServerLevel to) {
            EventHooks.firePlayerChangedDimensionEvent(player, from.dimension(), to.dimension());
        }
    }
}
