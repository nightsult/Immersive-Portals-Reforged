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
        List<ServerPlayer> local = players;
        if (levelHeightAccessor instanceof ServerLevel level) {
            for (int i = 0; i < players.size(); i++) {
                ServerPlayer player = players.get(i);
                if (player.level() != level) {
                    if (local == players) {
                        local = new ArrayList<>(players.subList(0, i));
                    }
                    RemoteViews.forward(player, level, packet);
                } else if (local != players) {
                    local.add(player);
                }
            }
        }
        original.call(local, packet);
    }
}
