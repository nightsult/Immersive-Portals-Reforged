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

public record CrossingPayload(UUID portal, String fromDimension, double eyeX, double eyeY, double eyeZ,
                              double velocityX, double velocityY, double velocityZ, boolean switched)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    //? if >=1.21 {
    public static final Type<CrossingPayload> TYPE = new Type<>(Ids.make("crossing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrossingPayload> CODEC =
        StreamCodec.of((buf, p) -> p.write(buf), CrossingPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    //?} else {
    /*public static final ResourceLocation ID = Ids.make("crossing");
    *///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(portal);
        buf.writeUtf(fromDimension, 256);
        buf.writeDouble(eyeX);
        buf.writeDouble(eyeY);
        buf.writeDouble(eyeZ);
        buf.writeDouble(velocityX);
        buf.writeDouble(velocityY);
        buf.writeDouble(velocityZ);
        buf.writeBoolean(switched);
    }

    public static CrossingPayload read(FriendlyByteBuf buf) {
        return new CrossingPayload(buf.readUUID(), buf.readUtf(256), buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean());
    }
}
