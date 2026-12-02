package net.night.ipreforged.net;

import net.minecraft.network.FriendlyByteBuf;
import net.night.ipreforged.bridge.Ids;

import java.util.UUID;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

public record TravelPayload(UUID portal, String dimension, String dimensionType, boolean flat, int seaLevel,
                            double x, double y, double z, float yaw, float pitch,
                            double velocityX, double velocityY, double velocityZ, int teleportId)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    public static final int NOTHING_TO_CONFIRM = -1;

    public static final UUID NO_PORTAL = new UUID(0L, 0L);

    //? if >=1.21 {
    public static final Type<TravelPayload> TYPE = new Type<>(Ids.make("travel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TravelPayload> CODEC =
        StreamCodec.of((buf, p) -> p.write(buf), TravelPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    //?} else {
    /*public static final ResourceLocation ID = Ids.make("travel");
    *///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(portal);
        buf.writeUtf(dimension, 256);
        buf.writeUtf(dimensionType, 256);
        buf.writeBoolean(flat);
        buf.writeVarInt(seaLevel);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeDouble(velocityX);
        buf.writeDouble(velocityY);
        buf.writeDouble(velocityZ);
        buf.writeVarInt(teleportId);
    }

    public static TravelPayload read(FriendlyByteBuf buf) {
        return new TravelPayload(buf.readUUID(), buf.readUtf(256), buf.readUtf(256), buf.readBoolean(), buf.readVarInt(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
    }
}
