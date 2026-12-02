package net.night.ipreforged.server.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.remote.RemoteCalls;
import net.night.ipreforged.api.remote.RemoteEntry;
import net.night.ipreforged.api.remote.RemoteSide;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RpcServerTest {

    private static final boolean ENABLED = !"false".equals(System.getProperty("ipreforged.devtest", "false"));
    private static final String ANSWER = "net.night.ipreforged.client.dev.RpcClientTest#answer";
    private static final List<String> PICKED = new ArrayList<>();
    private static boolean unmarkedRan;

    private RpcServerTest() {
    }

    public static void unmarked(ServerPlayer player, int value) {
        unmarkedRan = true;
    }

    @RemoteEntry(RemoteSide.SERVER)
    public static void pick(ServerPlayer player, int value) {
        if (!ENABLED) {
            return;
        }
        PICKED.add("int");
    }

    @RemoteEntry(RemoteSide.SERVER)
    public static void pick(ServerPlayer player, long value) {
        if (!ENABLED) {
            return;
        }
        PICKED.add("long");
    }

    @RemoteEntry(RemoteSide.SERVER)
    public static void pick(ServerPlayer player, String value) {
        if (!ENABLED) {
            return;
        }
        PICKED.add("String");
    }

    @RemoteEntry(RemoteSide.SERVER)
    public static void echo(ServerPlayer player, boolean flag, byte tiny, short small, char letter, int number,
                            long big, float half, double pi, String text, String nothing, UUID uuid, Object id,
                            ResourceKey<Level> dimension, BlockPos pos, Vec3 point, CompoundTag tag, Component message,
                            ItemStack stack, Item item, Block block, BlockState state, Direction direction, byte[] bytes,
                            List<String> words, Map<String, Integer> counts, double widened) {
        if (!ENABLED) {
            return;
        }
        String report = "picked " + String.join(",", PICKED) + (unmarkedRan ? "; THE UNMARKED METHOD RAN" : "");
        PICKED.clear();
        RemoteCalls.callClient(player, ANSWER, flag, tiny, small, letter, number, big, half, pi, text, nothing, uuid, id,
            dimension, pos, point, tag, message, stack, item, block, state, direction, bytes, words, counts, widened,
            report);
    }
}
