package net.night.ipreforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.night.ipreforged.server.PacketRoute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Each loader's way for a mod to reach the players tracking a chunk. */
@Pseudo
@Mixin(targets = {
    "net.neoforged.neoforge.network.PacketDistributor",
    "net.minecraftforge.network.PacketDistributor",
    "net.fabricmc.fabric.api.networking.v1.PlayerLookup"
}, remap = false)
public abstract class TrackingPlayersMixin {

    @WrapOperation(method = {"sendToPlayersTrackingChunk", "tracking*", "name=/^lambda\\$trackingChunk\\$\\d+$/"},
        remap = false, require = 0, at = @At(value = "INVOKE", remap = true,
        target = "Lnet/minecraft/server/level/ChunkMap;getPlayers(Lnet/minecraft/world/level/ChunkPos;Z)Ljava/util/List;"))
    private static List<ServerPlayer> ipreforged$portalViewersToo(ChunkMap map, ChunkPos pos, boolean edgeOnly,
                                                                 Operation<List<ServerPlayer>> original) {
        return PacketRoute.withPortalViewers(((ChunkMapAccess) map).ipreforged$level(), pos, original.call(map, pos, edgeOnly));
    }
}
