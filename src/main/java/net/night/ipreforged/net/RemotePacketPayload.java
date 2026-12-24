package net.night.ipreforged.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.night.ipreforged.bridge.Ids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
//? if >=1.21 {
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundProjectilePowerPacket;
//?} else {
/*import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;
*///?}
//? if >=1.21.2 {
/*import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveMinecartPacket;
*///?} else {
import net.minecraft.network.protocol.game.ClientboundAddExperienceOrbPacket;
//?}

public record RemotePacketPayload(String dimension, Packet<ClientGamePacketListener> packet)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    private static final int BUNDLE = -1;

    //? if >=1.21 {
    private record Kind<T extends Packet<?>>(Class<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
    }

    private static final List<Kind<?>> KINDS = List.of(
        new Kind<>(ClientboundLevelChunkWithLightPacket.class, ClientboundLevelChunkWithLightPacket.STREAM_CODEC),
        new Kind<>(ClientboundForgetLevelChunkPacket.class, ClientboundForgetLevelChunkPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetTimePacket.class, ClientboundSetTimePacket.STREAM_CODEC),
        new Kind<>(ClientboundBlockUpdatePacket.class, ClientboundBlockUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundSectionBlocksUpdatePacket.class, ClientboundSectionBlocksUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundLightUpdatePacket.class, ClientboundLightUpdatePacket.STREAM_CODEC),
        new Kind<>(ClientboundBlockEntityDataPacket.class, ClientboundBlockEntityDataPacket.STREAM_CODEC),
        new Kind<>(ClientboundAddEntityPacket.class, ClientboundAddEntityPacket.STREAM_CODEC),
        new Kind<>(ClientboundRemoveEntitiesPacket.class, ClientboundRemoveEntitiesPacket.STREAM_CODEC),
        new Kind<>(ClientboundMoveEntityPacket.Pos.class, ClientboundMoveEntityPacket.Pos.STREAM_CODEC),
        new Kind<>(ClientboundMoveEntityPacket.PosRot.class, ClientboundMoveEntityPacket.PosRot.STREAM_CODEC),
        new Kind<>(ClientboundMoveEntityPacket.Rot.class, ClientboundMoveEntityPacket.Rot.STREAM_CODEC),
        new Kind<>(ClientboundTeleportEntityPacket.class, ClientboundTeleportEntityPacket.STREAM_CODEC),
        new Kind<>(ClientboundRotateHeadPacket.class, ClientboundRotateHeadPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetEntityDataPacket.class, ClientboundSetEntityDataPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetEntityMotionPacket.class, ClientboundSetEntityMotionPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetEquipmentPacket.class, ClientboundSetEquipmentPacket.STREAM_CODEC),
        new Kind<>(ClientboundUpdateAttributesPacket.class, ClientboundUpdateAttributesPacket.STREAM_CODEC),
        new Kind<>(ClientboundAnimatePacket.class, ClientboundAnimatePacket.STREAM_CODEC),
        new Kind<>(ClientboundEntityEventPacket.class, ClientboundEntityEventPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetPassengersPacket.class, ClientboundSetPassengersPacket.STREAM_CODEC),
        new Kind<>(ClientboundSetEntityLinkPacket.class, ClientboundSetEntityLinkPacket.STREAM_CODEC),
        new Kind<>(ClientboundHurtAnimationPacket.class, ClientboundHurtAnimationPacket.STREAM_CODEC),
        new Kind<>(ClientboundDamageEventPacket.class, ClientboundDamageEventPacket.STREAM_CODEC),
        //? if >=1.21.2 {
        /*new Kind<>(ClientboundEntityPositionSyncPacket.class, ClientboundEntityPositionSyncPacket.STREAM_CODEC),
        new Kind<>(ClientboundMoveMinecartPacket.class, ClientboundMoveMinecartPacket.STREAM_CODEC),
        *///?} else {
        new Kind<>(ClientboundAddExperienceOrbPacket.class, ClientboundAddExperienceOrbPacket.STREAM_CODEC),
        //?}
        new Kind<>(ClientboundProjectilePowerPacket.class, ClientboundProjectilePowerPacket.STREAM_CODEC),
        new Kind<>(ClientboundCustomPayloadPacket.class, ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC));

    public static final Type<RemotePacketPayload> TYPE = new Type<>(Ids.make("remote_packet"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemotePacketPayload> CODEC = StreamCodec.of(
        (buf, p) -> {
            buf.writeUtf(p.dimension(), 256);
            if (p.packet() instanceof ClientboundBundlePacket bundle) {
                List<Packet<?>> parts = parts(bundle);
                buf.writeByte(BUNDLE);
                buf.writeVarInt(parts.size());
                for (Packet<?> part : parts) {
                    writePart(buf, () -> writePacket(buf, part));
                }
            } else {
                writePacket(buf, p.packet());
            }
        },
        buf -> {
            String dimension = buf.readUtf(256);
            int kind = buf.readByte();
            if (kind != BUNDLE) {
                return new RemotePacketPayload(dimension, readPacket(buf, kind));
            }
            int count = buf.readVarInt();
            List<Packet<?>> parts = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                parts.add(readPart(buf, () -> readPacket(buf, buf.readByte())));
            }
            return new RemotePacketPayload(dimension, bundle(parts));
        });

    private static void writePacket(RegistryFriendlyByteBuf buf, Packet<?> packet) {
        int kind = kindOf(packet);
        buf.writeByte(kind);
        encode(KINDS.get(kind), buf, packet);
    }

    @SuppressWarnings("unchecked")
    private static Packet<ClientGamePacketListener> readPacket(RegistryFriendlyByteBuf buf, int kind) {
        if (kind < 0 || kind >= KINDS.size()) {
            throw new IllegalArgumentException("unknown remote packet kind " + kind);
        }
        return (Packet<ClientGamePacketListener>) KINDS.get(kind).codec().decode(buf);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Packet<?>> void encode(Kind<T> kind, RegistryFriendlyByteBuf buf, Packet<?> packet) {
        kind.codec().encode(buf, (T) packet);
    }

    public static RemotePacketPayload roundTrip(RemotePacketPayload payload, RegistryAccess access) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            CODEC.encode(buf, payload);
            RemotePacketPayload copy = CODEC.decode(buf);
            if (buf.isReadable()) {
                throw new IllegalStateException(buf.readableBytes() + " bytes left after decoding " + payload.packet());
            }
            return copy;
        } finally {
            buf.release();
        }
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
        new Kind(ClientboundBlockEntityDataPacket.class, ClientboundBlockEntityDataPacket::new),
        new Kind(ClientboundAddEntityPacket.class, ClientboundAddEntityPacket::new),
        new Kind(ClientboundAddPlayerPacket.class, ClientboundAddPlayerPacket::new),
        new Kind(ClientboundAddExperienceOrbPacket.class, ClientboundAddExperienceOrbPacket::new),
        new Kind(ClientboundRemoveEntitiesPacket.class, ClientboundRemoveEntitiesPacket::new),
        new Kind(ClientboundMoveEntityPacket.Pos.class, ClientboundMoveEntityPacket.Pos::read),
        new Kind(ClientboundMoveEntityPacket.PosRot.class, ClientboundMoveEntityPacket.PosRot::read),
        new Kind(ClientboundMoveEntityPacket.Rot.class, ClientboundMoveEntityPacket.Rot::read),
        new Kind(ClientboundTeleportEntityPacket.class, ClientboundTeleportEntityPacket::new),
        new Kind(ClientboundRotateHeadPacket.class, ClientboundRotateHeadPacket::new),
        new Kind(ClientboundSetEntityDataPacket.class, ClientboundSetEntityDataPacket::new),
        new Kind(ClientboundSetEntityMotionPacket.class, ClientboundSetEntityMotionPacket::new),
        new Kind(ClientboundSetEquipmentPacket.class, ClientboundSetEquipmentPacket::new),
        new Kind(ClientboundUpdateAttributesPacket.class, ClientboundUpdateAttributesPacket::new),
        new Kind(ClientboundAnimatePacket.class, ClientboundAnimatePacket::new),
        new Kind(ClientboundEntityEventPacket.class, ClientboundEntityEventPacket::new),
        new Kind(ClientboundSetPassengersPacket.class, ClientboundSetPassengersPacket::new),
        new Kind(ClientboundSetEntityLinkPacket.class, ClientboundSetEntityLinkPacket::new),
        new Kind(ClientboundHurtAnimationPacket.class, ClientboundHurtAnimationPacket::new),
        new Kind(ClientboundDamageEventPacket.class, ClientboundDamageEventPacket::new),
        new Kind(ClientboundCustomPayloadPacket.class, ClientboundCustomPayloadPacket::new));

    public static final ResourceLocation ID = Ids.make("remote_packet");

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(dimension, 256);
        if (packet instanceof ClientboundBundlePacket bundle) {
            List<Packet<?>> parts = parts(bundle);
            buf.writeByte(BUNDLE);
            buf.writeVarInt(parts.size());
            for (Packet<?> part : parts) {
                writePart(buf, () -> writePacket(buf, part));
            }
        } else {
            writePacket(buf, packet);
        }
    }

    public static RemotePacketPayload read(FriendlyByteBuf buf) {
        String dimension = buf.readUtf(256);
        int kind = buf.readByte();
        if (kind != BUNDLE) {
            return new RemotePacketPayload(dimension, readPacket(buf, kind));
        }
        int count = buf.readVarInt();
        List<Packet<?>> parts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            parts.add(readPart(buf, () -> readPacket(buf, buf.readByte())));
        }
        return new RemotePacketPayload(dimension, bundle(parts));
    }

    private static void writePacket(FriendlyByteBuf buf, Packet<?> packet) {
        buf.writeByte(kindOf(packet));
        packet.write(buf);
    }

    private static Packet<ClientGamePacketListener> readPacket(FriendlyByteBuf buf, int kind) {
        if (kind < 0 || kind >= KINDS.size()) {
            throw new IllegalArgumentException("unknown remote packet kind " + kind);
        }
        return KINDS.get(kind).reader().apply(buf);
    }
    *///?}

    /** Packets of other mods read to the end of the buffer: each part is told where it ends. */
    private static void writePart(ByteBuf buf, Runnable writer) {
        int start = buf.writerIndex();
        buf.writeInt(0);
        writer.run();
        buf.setInt(start, buf.writerIndex() - start - Integer.BYTES);
    }

    private static <T> T readPart(ByteBuf buf, Supplier<T> reader) {
        int length = buf.readInt();
        if (length < 0 || length > buf.readableBytes()) {
            throw new IllegalArgumentException("remote packet part of " + length + " bytes, " + buf.readableBytes() + " left");
        }
        int last = buf.writerIndex();
        int end = buf.readerIndex() + length;
        buf.writerIndex(end);
        try {
            return reader.get();
        } finally {
            buf.writerIndex(last);
            buf.readerIndex(end);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Packet<ClientGamePacketListener> bundle(List<? extends Packet<?>> packets) {
        return new ClientboundBundlePacket((Iterable) packets);
    }

    private static List<Packet<?>> parts(ClientboundBundlePacket bundle) {
        List<Packet<?>> parts = new ArrayList<>();
        for (Packet<?> part : bundle.subPackets()) {
            parts.add(part);
        }
        return parts;
    }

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
