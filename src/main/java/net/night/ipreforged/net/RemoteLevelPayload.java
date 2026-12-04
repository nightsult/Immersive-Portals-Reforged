package net.night.ipreforged.net;

import net.minecraft.network.FriendlyByteBuf;
import net.night.ipreforged.bridge.Ids;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

public record RemoteLevelPayload(String dimension, String dimensionType, boolean flat,
                                 int centerX, int centerZ, int radius, int seaLevel)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    public static final int MAX_RADIUS = 128;

    //? if >=1.21 {
    public static final Type<RemoteLevelPayload> TYPE = new Type<>(Ids.make("remote_level"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoteLevelPayload> CODEC =
        StreamCodec.of((buf, p) -> p.write(buf), RemoteLevelPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    //?} else {
    /*public static final ResourceLocation ID = Ids.make("remote_level");
    *///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(dimension, 256);
        buf.writeUtf(dimensionType, 256);
        buf.writeBoolean(flat);
        buf.writeVarInt(centerX);
        buf.writeVarInt(centerZ);
        buf.writeVarInt(radius);
        buf.writeVarInt(seaLevel);
    }

    public static RemoteLevelPayload read(FriendlyByteBuf buf) {
        return new RemoteLevelPayload(buf.readUtf(256), buf.readUtf(256), buf.readBoolean(),
            buf.readVarInt(), buf.readVarInt(), Math.max(2, Math.min(MAX_RADIUS, buf.readVarInt())), buf.readVarInt());
    }
}
