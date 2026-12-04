package net.night.ipreforged.mixin;

import net.minecraft.network.protocol.Packet;
import net.night.ipreforged.server.RemoteViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.2 {
/*import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;
*///?}

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {

    //? if >=1.21.2 {
    /*@Inject(method = "sendToTrackingPlayers", at = @At("TAIL"))
    private void ipreforged$relay(Packet<? super ClientGamePacketListener> packet, CallbackInfo ci) {
        RemoteViews.relayEntityPacket(((TrackedEntityAccess) this).ipreforged$entity(), packet, null);
    }

    @Inject(method = "sendToTrackingPlayersFiltered", at = @At("TAIL"))
    private void ipreforged$relayFiltered(Packet<? super ClientGamePacketListener> packet, Predicate<ServerPlayer> filter,
                                          CallbackInfo ci) {
        RemoteViews.relayEntityPacket(((TrackedEntityAccess) this).ipreforged$entity(), packet, filter);
    }
    *///?} else {
    @Inject(method = "broadcast", at = @At("TAIL"))
    private void ipreforged$relay(Packet<?> packet, CallbackInfo ci) {
        RemoteViews.relayEntityPacket(((TrackedEntityAccess) this).ipreforged$entity(), packet, null);
    }
    //?}

    @Inject(method = "broadcastRemoved", at = @At("HEAD"))
    private void ipreforged$dropRemote(CallbackInfo ci) {
        RemoteViews.entityRemoved(((TrackedEntityAccess) this).ipreforged$entity());
    }
}
