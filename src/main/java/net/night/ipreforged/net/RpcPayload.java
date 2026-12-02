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

public record RpcPayload(boolean toClient, String target, byte[] arguments)
    //? if >=1.21 {
    implements CustomPacketPayload
    //?}
{

    public static final int MAX_TARGET_LENGTH = 512;
    public static final int MAX_BYTES_TO_CLIENT = 1_048_576;
    public static final int MAX_BYTES_TO_SERVER = 32_767;

    //? if >=1.21 {
    public static final Type<RpcPayload> TO_CLIENT = new Type<>(Ids.make("rpc_to_client"));
    public static final Type<RpcPayload> TO_SERVER = new Type<>(Ids.make("rpc_to_server"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RpcPayload> TO_CLIENT_CODEC =
        StreamCodec.of((buf, p) -> p.write(buf), buf -> read(buf, true));
    public static final StreamCodec<RegistryFriendlyByteBuf, RpcPayload> TO_SERVER_CODEC =
        StreamCodec.of((buf, p) -> p.write(buf), buf -> read(buf, false));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return toClient ? TO_CLIENT : TO_SERVER;
    }
    //?} else {
    /*public static final ResourceLocation TO_CLIENT_ID = Ids.make("rpc_to_client");
    public static final ResourceLocation TO_SERVER_ID = Ids.make("rpc_to_server");
    *///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(target, MAX_TARGET_LENGTH);
        buf.writeByteArray(arguments);
    }

    public static RpcPayload read(FriendlyByteBuf buf, boolean toClient) {
        String target = buf.readUtf(MAX_TARGET_LENGTH);
        byte[] arguments = buf.readByteArray(toClient ? MAX_BYTES_TO_CLIENT : MAX_BYTES_TO_SERVER);
        return new RpcPayload(toClient, target, arguments);
    }

    public int encodedSize() {
        int targetBytes = utf8Length(target);
        return varIntSize(targetBytes) + targetBytes + varIntSize(arguments.length) + arguments.length;
    }

    private static int varIntSize(int value) {
        int size = 1;
        while ((value & ~0x7F) != 0) {
            value >>>= 7;
            size++;
        }
        return size;
    }

    private static int utf8Length(String s) {
        int bytes = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }
}
