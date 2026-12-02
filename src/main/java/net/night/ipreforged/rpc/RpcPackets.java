package net.night.ipreforged.rpc;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.protocol.Packet;
import net.night.ipreforged.net.RpcPayload;

import java.util.Objects;
//? if >=1.21 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
*///?}

public final class RpcPackets {

    private RpcPackets() {
    }

    public static Packet<?> toClientPacket(RegistryAccess registries, String target, Object[] args) {
        RpcPayload payload = payload(true, registries, target, args);
        //? if >=1.21 {
        return new ClientboundCustomPayloadPacket(payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        payload.write(buf);
        return new ClientboundCustomPayloadPacket(RpcPayload.TO_CLIENT_ID, buf);
        *///?}
    }

    public static Packet<?> toServerPacket(RegistryAccess registries, String target, Object[] args) {
        RpcPayload payload = payload(false, registries, target, args);
        //? if >=1.21 {
        return new ServerboundCustomPayloadPacket(payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        payload.write(buf);
        return new ServerboundCustomPayloadPacket(RpcPayload.TO_SERVER_ID, buf);
        *///?}
    }

    private static RpcPayload payload(boolean toClient, RegistryAccess registries, String target, Object[] args) {
        Objects.requireNonNull(target, "target");
        if (target.isEmpty() || target.length() > RpcPayload.MAX_TARGET_LENGTH) {
            throw new IllegalArgumentException("A remote call target has 1 to " + RpcPayload.MAX_TARGET_LENGTH
                + " characters: \"" + target + "\"");
        }
        Object[] values = args != null ? args : new Object[] {null};
        RpcPayload payload = new RpcPayload(toClient, target, RpcCodec.encode(values, registries));
        int limit = toClient ? RpcPayload.MAX_BYTES_TO_CLIENT : RpcPayload.MAX_BYTES_TO_SERVER;
        int size = payload.encodedSize();
        if (size > limit) {
            throw new IllegalArgumentException("Remote call " + target + " takes " + size + " bytes; the limit "
                + (toClient ? "towards a client" : "towards the server") + " is " + limit);
        }
        return payload;
    }
}
