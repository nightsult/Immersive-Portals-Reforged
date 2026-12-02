package net.night.ipreforged.net;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.night.ipreforged.bridge.Ids;

import java.util.List;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;
*///?}

public record RemotePacketPayload(String dimension, Packet<ClientGamePacketListener> packet)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    //? if >=1.21 {
    private record Kind<T extends Packet<ClientGamePacketListener>>(Class<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
    }

    private static final List<Kind<?>> KINDS = List.of(
        new Kind<>(ClientboundLevelChunkWithLightPacket.class, ClientboundLevelChunkWithLightPacket.STREAM_CODEC),
        new Kind<>(ClientboundForgetLevelChunkPacket.class, ClientboundForgetLevelChunkPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetTimePacket.class, ClientboundSetTimePacket.STREAM_CODEC),
        new Kind<>(ClientboundBlockUpdatePacket.class, ClientboundBlockUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundSectionBlocksUpdatePacket.class, ClientboundSectionBlocksUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundLightUpdatePacket.class, ClientboundLightUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundBlockEntityDataPacket.class, ClientboundBlockEntityDataPacket.STREAM_CODEC));

    public static final Type<RemotePacketPayload> TYPE = new Type<>(Ids.make("remote_packet"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemotePacketPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeUtf(p.dimension(), 256);
            int kind = kindOf(p.packet());
            buf.writeByte(kind);
            encode(KINDS.get(kind), buf, p.packet());
        },
        buf -> {
            String dimension = buf.readUtf(256);
            int kind = buf.readByte();
            if (kind < 0 || kind >= KINDS.size()) {
                throw new IllegalArgumentException("unknown remote packet kind " + kind);
            }
            return new RemotePacketPayload(dimension, KINDS.get(kind).codec().decode(buf));
        });

    @SuppressWarnings("unchecked")
    private static <T extends Packet<ClientGamePacketListener>> void encode(Kind<T> kind, RegistryFriendlyByteBuf buf,
                                                                            Packet<ClientGamePacketListener> packet) {
        kind.codec().encode(buf, (T) packet);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    //?} else {
    /*private record Kind(Class<?> type, Function<FriendlyByteBuf, Packet<ClientGamePacketListener>> reader) {
    }

    private static final List<Kind> KINDS = List.of(
        new Kind(ClientboundLevelChunkWithLightPacket.class, ClientboundLevelChunkWithLightPacket::new),
        new Kind(ClientboundForgetLevelChunkPacket.class, ClientboundForgetLevelChunkPacket::new),
        new Kind(ClientboundSetTimePacket.class, ClientboundSetTimePacket::new),
        new Kind(ClientboundBlockUpdatePacket.class, ClientboundBlockUpdatePacket::new),
        new Kind(ClientboundSectionBlocksUpdatePacket.class, ClientboundSectionBlocksUpdatePacket::new),
        new Kind(ClientboundLightUpdatePacket.class, ClientboundLightUpdatePacket::new),
        new Kind(ClientboundBlockEntityDataPacket.class, ClientboundBlockEntityDataPacket::new));

    public static final ResourceLocation ID = Ids.make("remote_packet");

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(dimension, 256);
        buf.writeByte(kindOf(packet));
        packet.write(buf);
    }

    public static RemotePacketPayload read(FriendlyByteBuf buf) {
        String dimension = buf.readUtf(256);
        int kind = buf.readByte();
        if (kind < 0 || kind >= KINDS.size()) {
            throw new IllegalArgumentException("unknown remote packet kind " + kind);
        }
        return new RemotePacketPayload(dimension, KINDS.get(kind).reader().apply(buf));
    }
    *///?}

    public static boolean supports(Packet<?> packet) {
        for (int i = 0; i < KINDS.size(); i++) {
            if (KINDS.get(i).type().isInstance(packet)) {
                return true;
            }
        }
        return false;
    }

    private static int kindOf(Packet<?> packet) {
        for (int i = 0; i < KINDS.size(); i++) {
            if (KINDS.get(i).type().isInstance(packet)) {
                return i;
            }
        }
        throw new IllegalArgumentException("unsupported remote packet " + packet.getClass().getName());
    }
}
