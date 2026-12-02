package net.night.ipreforged.rpc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;

import java.util.UUID;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
//?}

public final class RpcCodec {

    private static final byte NULL = 0;
    private static final byte BOOLEAN = 1;
    private static final byte BYTE = 2;
    private static final byte SHORT = 3;
    private static final byte CHAR = 4;
    private static final byte INT = 5;
    private static final byte LONG = 6;
    private static final byte FLOAT = 7;
    private static final byte DOUBLE = 8;
    private static final byte STRING = 9;
    private static final byte UUID_VALUE = 10;
    private static final byte IDENTIFIER = 11;
    private static final byte REGISTRY_KEY = 12;
    private static final byte BLOCK_POS = 13;
    private static final byte VEC3 = 14;
    private static final byte NBT = 15;
    private static final byte TEXT = 16;
    private static final byte ITEM_STACK = 17;
    private static final byte ITEM = 18;
    private static final byte BLOCK = 19;
    private static final byte BLOCK_STATE = 20;
    private static final byte ENUM = 21;
    private static final byte BYTES = 22;
    private static final byte JSON = 23;

    private static final int MAX_STRING = 1 << 20;
    private static final int MAX_NAME = 1024;
    private static final int MAX_BYTES = 1 << 20;
    private static final int MAX_ARGUMENTS = 255;

    static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    record EnumName(String name) {
    }

    record Json(String text) {
    }

    private RpcCodec() {
    }

    public static byte[] encode(Object[] args, RegistryAccess registries) {
        if (args.length > MAX_ARGUMENTS) {
            throw new IllegalArgumentException(args.length + " arguments; a method takes at most " + MAX_ARGUMENTS);
        }
        ByteBuf raw = Unpooled.buffer();
        try {
            FriendlyByteBuf buf = wrap(raw, registries);
            buf.writeVarInt(args.length);
            for (int i = 0; i < args.length; i++) {
                try {
                    write(buf, args[i]);
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Argument " + (i + 1) + " (" + describe(args[i])
                        + ") cannot be sent: " + e.getMessage(), e);
                }
            }
            byte[] bytes = new byte[raw.readableBytes()];
            raw.readBytes(bytes);
            return bytes;
        } finally {
            raw.release();
        }
    }

    static Object[] decode(byte[] bytes, RegistryAccess registries) {
        FriendlyByteBuf buf = wrap(Unpooled.wrappedBuffer(bytes), registries);
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_ARGUMENTS) {
            throw new IllegalArgumentException("bad argument count " + count);
        }
        Object[] values = new Object[count];
        for (int i = 0; i < count; i++) {
            values[i] = read(buf);
        }
        if (buf.isReadable()) {
            throw new IllegalArgumentException(buf.readableBytes() + " bytes left after the arguments");
        }
        return values;
    }

    private static FriendlyByteBuf wrap(ByteBuf raw, RegistryAccess registries) {
        //? if >=1.21 {
        return new RegistryFriendlyByteBuf(raw, registries);
        //?} else {
        /*return new FriendlyByteBuf(raw);
        *///?}
    }

    private static void write(FriendlyByteBuf buf, Object value) {
        if (value == null) {
            buf.writeByte(NULL);
        } else if (value instanceof Boolean b) {
            buf.writeByte(BOOLEAN);
            buf.writeBoolean(b);
        } else if (value instanceof Byte b) {
            buf.writeByte(BYTE);
            buf.writeByte(b);
        } else if (value instanceof Short s) {
            buf.writeByte(SHORT);
            buf.writeShort(s);
        } else if (value instanceof Character c) {
            buf.writeByte(CHAR);
            buf.writeChar(c);
        } else if (value instanceof Integer i) {
            buf.writeByte(INT);
            buf.writeInt(i);
        } else if (value instanceof Long l) {
            buf.writeByte(LONG);
            buf.writeLong(l);
        } else if (value instanceof Float f) {
            buf.writeByte(FLOAT);
            buf.writeFloat(f);
        } else if (value instanceof Double d) {
            buf.writeByte(DOUBLE);
            buf.writeDouble(d);
        } else if (value instanceof String s) {
            buf.writeByte(STRING);
            buf.writeUtf(s, MAX_STRING);
        } else if (value instanceof UUID u) {
            buf.writeByte(UUID_VALUE);
            buf.writeUUID(u);
        } else if (Ids.isId(value)) {
            buf.writeByte(IDENTIFIER);
            buf.writeUtf(value.toString(), MAX_NAME);
        } else if (value instanceof ResourceKey<?> key) {
            buf.writeByte(REGISTRY_KEY);
            buf.writeUtf(key.registry().toString(), MAX_NAME);
            buf.writeUtf(Convert.keyId(key), MAX_NAME);
        } else if (value instanceof BlockPos pos) {
            buf.writeByte(BLOCK_POS);
            buf.writeBlockPos(pos);
        } else if (value instanceof Vec3 v) {
            buf.writeByte(VEC3);
            buf.writeDouble(v.x);
            buf.writeDouble(v.y);
            buf.writeDouble(v.z);
        } else if (value instanceof CompoundTag tag) {
            buf.writeByte(NBT);
            buf.writeNbt(tag);
        } else if (value instanceof Component text) {
            buf.writeByte(TEXT);
            //? if >=1.21 {
            ComponentSerialization.STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, text);
            //?} else {
            /*buf.writeComponent(text);
            *///?}
        } else if (value instanceof ItemStack stack) {
            buf.writeByte(ITEM_STACK);
            //? if >=1.21 {
            ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, stack);
            //?} else {
            /*buf.writeItem(stack);
            *///?}
        } else if (value instanceof Item item) {
            buf.writeByte(ITEM);
            buf.writeVarInt(BuiltInRegistries.ITEM.getId(item));
        } else if (value instanceof Block block) {
            buf.writeByte(BLOCK);
            buf.writeVarInt(BuiltInRegistries.BLOCK.getId(block));
        } else if (value instanceof BlockState state) {
            buf.writeByte(BLOCK_STATE);
            buf.writeVarInt(Block.getId(state));
        } else if (value instanceof Enum<?> constant) {
            buf.writeByte(ENUM);
            buf.writeUtf(constant.name(), MAX_NAME);
        } else if (value instanceof byte[] bytes) {
            buf.writeByte(BYTES);
            buf.writeByteArray(bytes);
        } else if (value instanceof Entity || value instanceof Level || value instanceof BlockEntity) {
            throw new IllegalArgumentException("a live game object cannot be sent: send what identifies it"
                + " (an entity's UUID or id, a dimension's ResourceKey, a block entity's BlockPos)");
        } else {
            String json;
            try {
                json = GSON.toJson(value);
            } catch (StackOverflowError e) {
                throw new IllegalArgumentException("Gson cannot write it (its fields refer back to it)");
            }
            buf.writeByte(JSON);
            buf.writeUtf(json, MAX_STRING);
        }
    }

    private static Object read(FriendlyByteBuf buf) {
        byte kind = buf.readByte();
        return switch (kind) {
            case NULL -> null;
            case BOOLEAN -> buf.readBoolean();
            case BYTE -> buf.readByte();
            case SHORT -> buf.readShort();
            case CHAR -> buf.readChar();
            case INT -> buf.readInt();
            case LONG -> buf.readLong();
            case FLOAT -> buf.readFloat();
            case DOUBLE -> buf.readDouble();
            case STRING -> buf.readUtf(MAX_STRING);
            case UUID_VALUE -> buf.readUUID();
            case IDENTIFIER -> Ids.parse(buf.readUtf(MAX_NAME));
            case REGISTRY_KEY -> {
                var registry = ResourceKey.createRegistryKey(Ids.parse(buf.readUtf(MAX_NAME)));
                yield ResourceKey.create(registry, Ids.parse(buf.readUtf(MAX_NAME)));
            }
            case BLOCK_POS -> buf.readBlockPos();
            case VEC3 -> new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            case NBT -> buf.readNbt();
            //? if >=1.21 {
            case TEXT -> ComponentSerialization.STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
            case ITEM_STACK -> ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
            //?} else {
            /*case TEXT -> buf.readComponent();
            case ITEM_STACK -> buf.readItem();
            *///?}
            case ITEM -> BuiltInRegistries.ITEM.byId(buf.readVarInt());
            case BLOCK -> BuiltInRegistries.BLOCK.byId(buf.readVarInt());
            case BLOCK_STATE -> Block.stateById(buf.readVarInt());
            case ENUM -> new EnumName(buf.readUtf(MAX_NAME));
            case BYTES -> buf.readByteArray(MAX_BYTES);
            case JSON -> new Json(buf.readUtf(MAX_STRING));
            default -> throw new IllegalArgumentException("unknown argument kind " + kind);
        };
    }

    static String describe(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof EnumName e) {
            return "enum constant " + e.name();
        }
        if (value instanceof Json) {
            return "JSON value";
        }
        return value.getClass().getSimpleName();
    }
}
