package net.night.ipreforged.platform.forge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.night.ipreforged.forge.ReforgedForge;
import net.night.ipreforged.mixin.ServerListenerAccessor;
import net.night.ipreforged.platform.Platform;

import java.nio.file.Path;

public final class PlatformsImpl {

    private PlatformsImpl() {
    }

    public static Platform create() {
        return new ForgePlatform();
    }

    private static final class ForgePlatform implements Platform {
        @Override
        public String loaderId() {
            return "forge";
        }

        @Override
        public boolean isModLoaded(String modId) {
            ModList list = ModList.get();
            return list != null && list.isLoaded(modId);
        }

        @Override
        public boolean isClientDist() {
            return FMLEnvironment.dist.isClient();
        }

        @Override
        public Path configDir() {
            return FMLPaths.CONFIGDIR.get();
        }

        @Override
        public boolean clientHasMod(ServerPlayer player) {
            return ReforgedForge.TRAVEL.isRemotePresent(((ServerListenerAccessor) player.connection).ipreforged$connection());
        }

        @Override
        public void onPlayerChangedLevel(ServerPlayer player, ServerLevel from, ServerLevel to) {
            ForgeEventFactory.firePlayerChangedDimensionEvent(player, from.dimension(), to.dimension());
        }
    }
}
