package net.night.ipreforged.platform.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.night.ipreforged.platform.Platform;

import java.nio.file.Path;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.night.ipreforged.net.TravelPayload;
//? if <1.21.2 {
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
//?} else {
/*import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
*///?}

public final class PlatformsImpl {

    private PlatformsImpl() {
    }

    public static Platform create() {
        return new FabricPlatform();
    }

    private static final class FabricPlatform implements Platform {
        @Override
        public String loaderId() {
            return "fabric";
        }

        @Override
        public boolean isModLoaded(String modId) {
            return FabricLoader.getInstance().isModLoaded(modId);
        }

        @Override
        public boolean isClientDist() {
            return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        }

        @Override
        public Path configDir() {
            return FabricLoader.getInstance().getConfigDir();
        }

        @Override
        public boolean clientHasMod(ServerPlayer player) {
            //? if >=1.21 {
            return ServerPlayNetworking.canSend(player, TravelPayload.TYPE);
            //?} else {
            /*return ServerPlayNetworking.canSend(player, TravelPayload.ID);
            *///?}
        }

        @Override
        public void onPlayerChangedLevel(ServerPlayer player, ServerLevel from, ServerLevel to) {
            //? if <1.21.2 {
            ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.invoker().afterChangeWorld(player, from, to);
            //?} else {
            /*ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.invoker().afterChangeLevel(player, from, to);
            *///?}
        }
    }
}
