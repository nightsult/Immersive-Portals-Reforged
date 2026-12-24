package net.night.ipreforged.server.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.platform.Platforms;
import net.night.ipreforged.rpc.RpcPackets;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.function.Supplier;
//? if >=1.21 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}

/** Sends a packet the way another mod updates one of its blocks: through the loader, to whoever tracks the chunk. */
public final class ModPayloadSender {

    private static final String RECEIVER = "net.night.ipreforged.client.dev.ModPayloadTest#arrived";

    private ModPayloadSender() {
    }

    public static void send(MinecraftServer server, String dimension, BlockPos pos) {
        ServerLevel level = server.getLevel(Ids.dimension(dimension));
        Packet<?> packet = RpcPackets.toClientPacket(server.registryAccess(), RECEIVER, new Object[] {dimension});
        try {
            sendThroughLoader(level, pos, packet);
        } catch (ReflectiveOperationException e) {
            Reforged.LOG.error("[devtest] FAILED: mod packets: the loader's way to send them was not found", e);
        }
    }

    /** A rod dressed as a gold block, the way the item of Cable Facades does it: it has to look like gold from here. */
    public static void placeFacade(MinecraftServer server, String dimension, BlockPos pos) {
        if (!Platforms.get().isModLoaded("cable_facades")) {
            return;
        }
        ServerLevel level = server.getLevel(Ids.dimension(dimension));
        for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            BlockState state = level.getBlockState(cell);
            if (!state.is(Blocks.OBSIDIAN) && !state.is(ReforgedContent.portalLight())) {
                level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(pos, Blocks.END_ROD.defaultBlockState());
        try {
            Class<?> type = Class.forName("com.portingdeadmods.cable_facades.data.CableFacadeSavedData");
            Object data = type.getMethod("get", ServerLevel.class).invoke(null, level);
            type.getMethod("addFacade", BlockPos.class, BlockState.class).invoke(data, pos, Blocks.GOLD_BLOCK.defaultBlockState());
            Reforged.LOG.info("[devtest] facade: a rod that looks like gold stands at {} in {}", pos, dimension);
        } catch (ReflectiveOperationException | LinkageError e) {
            Reforged.LOG.error("[devtest] FAILED: facade: could not be placed", e);
        }
    }

    private static void sendThroughLoader(ServerLevel level, BlockPos pos, Packet<?> packet) throws ReflectiveOperationException {
        ChunkPos chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
        switch (Platforms.get().loaderId()) {
            case "fabric" -> {
                Class<?> lookup = Class.forName("net.fabricmc.fabric.api.networking.v1.PlayerLookup");
                Method tracking = lookup.getMethod("tracking", ServerLevel.class, BlockPos.class);
                for (Object player : (Collection<?>) tracking.invoke(null, level, pos)) {
                    ((ServerPlayer) player).connection.send(packet);
                }
            }
            //? if >=1.21 {
            case "neoforge" -> {
                Class<?> distributor = Class.forName("net.neoforged.neoforge.network.PacketDistributor");
                distributor.getMethod("sendToPlayersTrackingChunk", ServerLevel.class, ChunkPos.class, CustomPacketPayload.class,
                    CustomPacketPayload[].class).invoke(null, level, chunk, ((ClientboundCustomPayloadPacket) packet).payload(),
                    Array.newInstance(CustomPacketPayload.class, 0));
            }
            //?}
            case "forge" -> {
                Class<?> distributor = Class.forName("net.minecraftforge.network.PacketDistributor");
                Object toChunk = distributor.getField("TRACKING_CHUNK").get(null);
                Supplier<Object> where = () -> level.getChunkAt(pos);
                Object target = distributor.getMethod("with", Supplier.class).invoke(toChunk, where);
                target.getClass().getMethod("send", Packet.class).invoke(target, packet);
            }
            default -> throw new ClassNotFoundException(Platforms.get().loaderId());
        }
    }
}
