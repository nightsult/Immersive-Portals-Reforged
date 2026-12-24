package net.night.ipreforged.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.night.ipreforged.server.PacketRoute;
import net.night.ipreforged.server.SeamlessTravel;
import org.spongepowered.asm.mixin.Mixin;
//? if =1.20.1 {
/*import net.minecraft.network.PacketSendListener;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
*///?} elif =1.21.1 {
import net.minecraft.network.PacketSendListener;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
//?} else {
/*import io.netty.channel.ChannelFutureListener;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
*///?}

//? if =1.20.1 {
/*@Mixin(ServerGamePacketListenerImpl.class)
*///?} else {
@Mixin(ServerCommonPacketListenerImpl.class)
//?}
public abstract class ServerGamePacketListenerMixin {

    //? if <1.21.2 {
    @WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V")
    private void ipreforged$keepChunksWhileTravelling(Packet<?> packet, PacketSendListener listener, Operation<Void> original) {
        if (packet instanceof ClientboundForgetLevelChunkPacket && SeamlessTravel.keepsChunks(this)) {
            return;
        }
        if (PacketRoute.redirect(this, packet)) {
            return;
        }
        original.call(packet, listener);
    }
    //?} else {
    /*@WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V")
    private void ipreforged$keepChunksWhileTravelling(Packet<?> packet, ChannelFutureListener listener, Operation<Void> original) {
        if (packet instanceof ClientboundForgetLevelChunkPacket && SeamlessTravel.keepsChunks(this)) {
            return;
        }
        if (PacketRoute.redirect(this, packet)) {
            return;
        }
        original.call(packet, listener);
    }
    *///?}
}
