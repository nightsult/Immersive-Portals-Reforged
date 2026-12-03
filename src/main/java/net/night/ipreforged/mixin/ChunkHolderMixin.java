package net.night.ipreforged.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.night.ipreforged.server.RemoteViews;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(ChunkHolder.class)
public abstract class ChunkHolderMixin {

    @Shadow
    @Final
    private LevelHeightAccessor levelHeightAccessor;

    @WrapOperation(method = "broadcastChanges", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ChunkHolder$PlayerProvider;getPlayers(Lnet/minecraft/world/level/ChunkPos;Z)Ljava/util/List;"))
    private List<ServerPlayer> ipreforged$withPortalViewers(ChunkHolder.PlayerProvider provider, ChunkPos pos, boolean edgeOnly,
                                                           Operation<List<ServerPlayer>> original) {
        List<ServerPlayer> players = original.call(provider, pos, edgeOnly);
        if (!(levelHeightAccessor instanceof ServerLevel level)) {
            return players;
        }
        List<ServerPlayer> viewers = RemoteViews.portalViewers(level, pos);
        if (viewers.isEmpty()) {
            return players;
        }
        List<ServerPlayer> all = new ArrayList<>(players.size() + viewers.size());
        all.addAll(players);
        all.addAll(viewers);
        return all;
    }

    @WrapMethod(method = "broadcast", require = 0)
    private void ipreforged$servePortalViewers(List<ServerPlayer> players, Packet<?> packet, Operation<Void> original) {
        if (!(levelHeightAccessor instanceof ServerLevel level) || !hasPlayerElsewhere(players, level)) {
            original.call(players, packet);
            return;
        }
        List<ServerPlayer> local = new ArrayList<>(players.size());
        for (ServerPlayer player : players) {
            if (player.level() == level) {
                local.add(player);
            } else {
                RemoteViews.forward(player, level, packet);
            }
        }
        original.call(local, packet);
    }

    @Unique
    private static boolean hasPlayerElsewhere(List<ServerPlayer> players, ServerLevel level) {
        for (ServerPlayer player : players) {
            if (player.level() != level) {
                return true;
            }
        }
        return false;
    }
}
