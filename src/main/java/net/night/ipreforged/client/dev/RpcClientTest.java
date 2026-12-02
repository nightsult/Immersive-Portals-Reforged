package net.night.ipreforged.client.dev;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteCalls;
import net.night.ipreforged.api.remote.RemoteEntry;
import net.night.ipreforged.api.remote.RemoteSide;
import net.night.ipreforged.bridge.Ids;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class RpcClientTest {

    private static final String ECHO = "net.night.ipreforged.server.dev.RpcServerTest";
    private static final String[] NAMES = {"boolean", "byte", "short", "char", "int", "long", "float", "double",
        "String", "null", "UUID", "identifier", "dimension key", "BlockPos", "Vec3", "CompoundTag", "Component",
        "ItemStack", "Item", "Block", "BlockState", "enum", "byte[]", "List (Gson)", "Map (Gson)", "int as double"};

    private static Object[] sent;
    private static String verdict;

    private RpcClientTest() {
    }

    static void start() {
        verdict = null;
        CompoundTag tag = new CompoundTag();
        tag.putString("name", "probe");
        tag.putInt("count", 42);
        sent = new Object[] {true, (byte) -5, (short) 1234, 'ç', -123456, Long.MIN_VALUE + 7, 1.5f, Math.PI,
            "ação ✓ 门", null, new UUID(0x1234567890abcdefL, 0xfedcba0987654321L), Ids.make("probe"),
            Level.NETHER, new BlockPos(-12, 64, 300000), new Vec3(0.25, -1.0e-3, 1.0e7), tag,
            Component.literal("hello").withStyle(ChatFormatting.GOLD), new ItemStack(Items.GOLDEN_APPLE, 5),
            Items.DIAMOND, Blocks.OBSIDIAN, Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
            Direction.WEST, new byte[] {1, 2, 3, -1}, List.of("a", "b"), Map.of("x", 1), 3};
        RemoteCalls.callServer(ECHO + "#unmarked", 1);
        RemoteCalls.callServer(ECHO + "#pick", 7);
        RemoteCalls.callServer(ECHO + "#pick", "seven");
        RemoteCalls.callServer(ECHO + ".pick", 7L);
        RemoteCalls.callServer(ECHO + "#echo", sent);
    }

    static void finish() {
        if (verdict == null) {
            log("FAILED: remote calls: no answer from the server");
        }
    }

    @RemoteEntry(RemoteSide.CLIENT)
    public static void answer(boolean flag, byte tiny, short small, char letter, int number, long big, float half,
                              double pi, String text, String nothing, UUID uuid, Object id, ResourceKey<Level> dimension,
                              BlockPos pos, Vec3 point, CompoundTag tag, Component message, ItemStack stack, Item item,
                              Block block, BlockState state, Direction direction, byte[] bytes, List<String> words,
                              Map<String, Integer> counts, double widened, String report) {
        Object[] got = {flag, tiny, small, letter, number, big, half, pi, text, nothing, uuid, id, dimension, pos, point,
            tag, message, stack, item, block, state, direction, bytes, words, counts, widened};
        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < got.length; i++) {
            Object expected = i == got.length - 1 ? (Object) 3.0 : sent[i];
            if (!same(expected, got[i])) {
                wrong.add(NAMES[i] + " (sent " + expected + ", got " + got[i] + ")");
            }
        }
        boolean picksRight = report.startsWith("picked int,String,long") && !report.contains("UNMARKED");
        if (wrong.isEmpty() && picksRight) {
            verdict = "ok";
            log("remote calls: " + got.length + " values came back intact, overloads " + report.substring(7)
                + ", the unmarked method was refused");
        } else {
            verdict = "failed";
            for (String w : wrong) {
                log("FAILED: remote calls: " + w);
            }
            if (!picksRight) {
                log("FAILED: remote calls: " + report + " (expected int,String,long and the unmarked method refused)");
            }
        }
    }

    private static boolean same(Object a, Object b) {
        if (a instanceof byte[] x && b instanceof byte[] y) {
            return Arrays.equals(x, y);
        }
        if (a instanceof ItemStack x && b instanceof ItemStack y) {
            return ItemStack.matches(x, y);
        }
        return Objects.equals(a, b);
    }

    private static void log(String message) {
        Reforged.LOG.info("[devtest] {}", message);
    }
}
