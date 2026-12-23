package net.night.ipreforged.server;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteCalls;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.core.plan.LoadPlan;
import net.night.ipreforged.platform.Platforms;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Cable Facades tells only the players of a chunk's own level about its facades; this tells those who see it through a portal. */
final class FacadeSync {

    private static final String RECEIVER = "net.night.ipreforged.client.FacadeStore#receive";
    private static final String DATA = "com.portingdeadmods.cable_facades.data.";

    private static boolean ready;
    private static boolean off;
    private static Method savedData;
    private static Method chunkFacades;
    private static Method chunkMap;
    private static Method type;
    private static Method full;
    private static Method sides;

    private FacadeSync() {
    }

    static void tick(MinecraftServer server, ServerPlayer player, Map<String, Set<Long>> sent, Map<String, Map<Long, Integer>> known) {
        if (!enabled()) {
            return;
        }
        known.keySet().retainAll(sent.keySet());
        for (Map.Entry<String, Set<Long>> e : sent.entrySet()) {
            ServerLevel level = server.getLevel(Ids.dimension(e.getKey()));
            if (level != null) {
                sync(player, level, e.getKey(), e.getValue(), known.computeIfAbsent(e.getKey(), d -> new HashMap<>()));
            }
        }
    }

    /** Sends what changed since {@code known}; pass an empty map to send every facade of the chunks. */
    static void sync(ServerPlayer player, ServerLevel level, String dimension, Set<Long> chunks, Map<Long, Integer> known) {
        if (!enabled() || chunks.isEmpty()) {
            return;
        }
        known.keySet().retainAll(chunks);
        try {
            Object data = savedData.invoke(null, level);
            for (long key : chunks) {
                int x = LoadPlan.keyX(key);
                int z = LoadPlan.keyZ(key);
                Object holder = chunkFacades.invoke(data, new ChunkPos(x, z));
                Map<?, ?> facades = holder == null ? Map.of() : (Map<?, ?>) chunkMap.invoke(holder);
                Integer before = known.get(key);
                if (facades.isEmpty() ? before == null : before != null && before == facades.hashCode()) {
                    continue;
                }
                RemoteCalls.callClient(player, RECEIVER, dimension, x, z, encode(facades));
                if (facades.isEmpty()) {
                    known.remove(key);
                } else {
                    known.put(key, facades.hashCode());
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            giveUp(e);
        }
    }

    private static byte[] encode(Map<?, ?> facades) throws ReflectiveOperationException {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buf.writeVarInt(facades.size());
            for (Map.Entry<?, ?> e : facades.entrySet()) {
                buf.writeBlockPos((BlockPos) e.getKey());
                buf.writeUtf(type.invoke(e.getValue()).toString(), 256);
                writeState(buf, (BlockState) full.invoke(e.getValue()));
                Map<?, ?> covers = (Map<?, ?>) sides.invoke(e.getValue());
                buf.writeByte(covers == null ? 0 : covers.size());
                if (covers != null) {
                    for (Map.Entry<?, ?> cover : covers.entrySet()) {
                        buf.writeEnum((Direction) cover.getKey());
                        writeState(buf, (BlockState) cover.getValue());
                    }
                }
            }
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return bytes;
        } finally {
            buf.release();
        }
    }

    private static void writeState(FriendlyByteBuf buf, BlockState state) {
        buf.writeVarInt(state == null ? 0 : Block.getId(state) + 1);
    }

    private static boolean enabled() {
        if (!ready && !off) {
            if (!Platforms.get().isModLoaded("cable_facades")) {
                off = true;
                return false;
            }
            try {
                Class<?> saved = Class.forName(DATA + "CableFacadeSavedData");
                Class<?> facade = Class.forName(DATA + "FacadeData");
                savedData = saved.getMethod("get", ServerLevel.class);
                chunkFacades = saved.getMethod("getFacadeMapForChunk", ChunkPos.class);
                chunkMap = Class.forName(DATA + "helper.ChunkFacadeMap").getMethod("getChunkMap");
                type = facade.getMethod("facadeType");
                full = facade.getMethod("fullBlock");
                sides = facade.getMethod("directional");
                ready = true;
                Reforged.LOG.info("Cable Facades found: its facades show through portals");
            } catch (ReflectiveOperationException | LinkageError e) {
                giveUp(e);
            }
        }
        return ready && !off;
    }

    private static void giveUp(Throwable problem) {
        off = true;
        Reforged.LOG.warn("This version of Cable Facades is not understood: its facades do not show through portals", problem);
    }
}
