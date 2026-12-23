package net.night.ipreforged.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.mixin.EntityInvoker;
import net.night.ipreforged.mixin.TeleportAwaitAccessor;
import net.night.ipreforged.mixin.ServerPlayerAccess;
import net.night.ipreforged.net.TravelPayload;
import net.night.ipreforged.platform.Platforms;

import net.minecraft.world.level.ChunkPos;
import net.night.ipreforged.core.plan.LoadPlan;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
//? if >=1.21 {
import net.minecraft.server.level.ChunkMap;
//?}
//? if >=1.21 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
*///?}

public final class SeamlessTravel {

    private static final Set<Object> KEEPING_CHUNKS = Collections.newSetFromMap(new IdentityHashMap<>());

    private static final Map<Object, Held> HELD = new IdentityHashMap<>();
    private static final long HOLD_NANOS = 10_000_000_000L;

    private record Held(Set<Long> chunks, long until) {
    }

    private SeamlessTravel() {
    }

    public static boolean keepsChunks(Object listener) {
        return !KEEPING_CHUNKS.isEmpty() && KEEPING_CHUNKS.contains(listener);
    }

    public static boolean clientHolds(Object sender, ChunkPos pos) {
        if (HELD.isEmpty()) {
            return false;
        }
        Held held = HELD.get(sender);
        if (held == null) {
            return false;
        }
        if (System.nanoTime() > held.until()) {
            HELD.remove(sender);
            return false;
        }
        return held.chunks().remove(Convert.chunkKey(pos));
    }

    private static final Map<UUID, Arrival> ARRIVALS = new HashMap<>();

    private record Arrival(Vec3 feet, int tick) {
    }

    public static void watchArrivals(MinecraftServer server) {
        if (!Reforged.DIAGNOSTICS || ARRIVALS.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        ARRIVALS.entrySet().removeIf(e -> {
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            Arrival arrival = e.getValue();
            if (player == null || now - arrival.tick() > 10) {
                return true;
            }
            double jump = player.position().distanceTo(arrival.feet());
            if (jump > 4.0 + 1.5 * (now - arrival.tick())) {
                Reforged.LOG.info("Position jumped {} blocks {} ticks after the travel (movement from before the switch)",
                    String.format(java.util.Locale.ROOT, "%.1f", jump), now - arrival.tick());
                return true;
            }
            return false;
        });
    }

    public static boolean available(ServerPlayer player) {
        return Platforms.get().clientHasMod(player);
    }

    public static ServerPlayer move(ServerPlayer player, ServerLevel to, PortalSnapshot portal, Vec3 feet,
                                    float yaw, float pitch, Vec3 velocity, boolean clientSwitched) {
        return move(player, to, portal.id(), feet, yaw, pitch, velocity, clientSwitched);
    }

    /** With {@link TravelPayload#NO_PORTAL} the client takes the position as sent instead of carrying its own through. */
    static ServerPlayer move(ServerPlayer player, ServerLevel to, UUID portal, Vec3 feet,
                             float yaw, float pitch, Vec3 velocity, boolean clientSwitched) {
        long started = System.nanoTime();
        MinecraftServer server = to.getServer();
        //? if >=1.21.2 {
        /*ServerLevel from = player.level();
        *///?} else {
        ServerLevel from = player.serverLevel();
        //?}
        String fromDim = Convert.dimensionId(from.dimension());
        String toDim = Convert.dimensionId(to.dimension());
        Set<Long> streamed = RemoteViewsImpl.streamed(player, toDim);
        Set<Long> leftBehind = clientChunks(player, from);
        int leftX = player.getBlockX() >> 4;
        int leftZ = player.getBlockZ() >> 4;
        Vec3 oldPosition = player.position();
        player.stopRiding();

        KEEPING_CHUNKS.add(player.connection);
        try {
            from.removePlayerImmediately(player, Entity.RemovalReason.CHANGED_DIMENSION);
        } finally {
            KEEPING_CHUNKS.remove(player.connection);
        }
        ((EntityInvoker) player).ipreforged$unsetRemoved();

        TeleportAwaitAccessor gate = (TeleportAwaitAccessor) player.connection;
        int teleportId = clientSwitched ? TravelPayload.NOTHING_TO_CONFIRM : nextTeleportId(gate);
        send(player, new TravelPayload(portal, Convert.dimensionId(to.dimension()), Convert.dimensionTypeId(to),
            to.isFlat(), to.getSeaLevel(), feet.x, feet.y, feet.z, yaw, pitch, velocity.x, velocity.y, velocity.z, teleportId));

        //? if >=1.21.2 {
        /*player.snapTo(feet.x, feet.y, feet.z, yaw, pitch);
        *///?} else {
        player.moveTo(feet.x, feet.y, feet.z, yaw, pitch);
        //?}
        player.setDeltaMovement(velocity);
        player.setServerLevel(to);
        holdBack(player, streamed);
        to.addDuringTeleport(player);
        player.connection.resetPosition();
        if (!clientSwitched) {
            gate.ipreforged$setAwaitingTeleport(teleportId);
            gate.ipreforged$setAwaitingPosition(feet);
            gate.ipreforged$setAwaitingTeleportTime(gate.ipreforged$tickCount());
        }
        RemoteViewsImpl.handOver(player, toDim, fromDim, leftBehind, leftX, leftZ, server.getPlayerList().getViewDistance());
        FacadeSync.sync(player, to, toDim, streamed, new HashMap<>());
        FacadeSync.sync(player, from, fromDim, leftBehind, new HashMap<>());
        if (Reforged.DIAGNOSTICS) {
            ARRIVALS.put(player.getUUID(), new Arrival(feet, server.getTickCount()));
        }

        ServerPlayerAccess access = (ServerPlayerAccess) player;
        if (from.dimension() == Level.OVERWORLD && to.dimension() == Level.NETHER) {
            access.ipreforged$setEnteredNetherPosition(oldPosition);
        }
        access.ipreforged$triggerDimensionChangeTriggers(from);
        server.getPlayerList().sendLevelInfo(player, to);
        server.getPlayerList().sendAllPlayerInfo(player);
        Platforms.get().onPlayerChangedLevel(player, from, to);

        Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG)
            .log("Seamless travel ({}): {} {} -> {} at {} ({} ms; the client already holds {} chunks there and keeps {} of the level left)",
                clientSwitched ? "the client crossed" : "the server moved the player", player.getName().getString(), fromDim,
                toDim, feet, (System.nanoTime() - started) / 1_000_000L, streamed.size(), leftBehind.size());
        return player;
    }

    public static void sendBack(ServerPlayer player) {
        //? if >=1.21.2 {
        /*ServerLevel level = player.level();
        *///?} else {
        ServerLevel level = player.serverLevel();
        //?}
        TeleportAwaitAccessor gate = (TeleportAwaitAccessor) player.connection;
        int teleportId = nextTeleportId(gate);
        Vec3 feet = player.position();
        Vec3 velocity = player.getDeltaMovement();
        send(player, new TravelPayload(TravelPayload.NO_PORTAL, Convert.dimensionId(level.dimension()), Convert.dimensionTypeId(level),
            level.isFlat(), level.getSeaLevel(), feet.x, feet.y, feet.z, player.getYRot(), player.getXRot(),
            velocity.x, velocity.y, velocity.z, teleportId));
        gate.ipreforged$setAwaitingTeleport(teleportId);
        gate.ipreforged$setAwaitingPosition(feet);
        gate.ipreforged$setAwaitingTeleportTime(gate.ipreforged$tickCount());
    }

    private static int nextTeleportId(TeleportAwaitAccessor gate) {
        int id = gate.ipreforged$awaitingTeleport() + 1;
        return id == Integer.MAX_VALUE ? 0 : id;
    }

    private static void send(ServerPlayer player, TravelPayload travel) {
        //? if >=1.21 {
        player.connection.send(new ClientboundCustomPayloadPacket(travel));
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        travel.write(buf);
        player.connection.send(new ClientboundCustomPayloadPacket(TravelPayload.ID, buf));
        *///?}
    }

    private static void holdBack(ServerPlayer player, Set<Long> streamed) {
        long now = System.nanoTime();
        HELD.values().removeIf(held -> now > held.until());
        Set<Long> chunks = new HashSet<>();
        for (long key : streamed) {
            chunks.add(Convert.chunkKey(new ChunkPos(LoadPlan.keyX(key), LoadPlan.keyZ(key))));
        }
        //? if >=1.21 {
        Object sender = player.connection.chunkSender;
        //?} else {
        /*Object sender = player;
        *///?}
        HELD.put(sender, new Held(chunks, now + HOLD_NANOS));
    }

    private static Set<Long> clientChunks(ServerPlayer player, ServerLevel level) {
        //? if >=1.21 {
        Set<Long> chunks = new HashSet<>();
        ChunkMap map = level.getChunkSource().chunkMap;
        player.getChunkTrackingView().forEach(pos -> {
            long key = Convert.chunkKey(pos);
            if (!player.connection.chunkSender.isPending(key) && map.getChunkToSend(key) != null) {
                chunks.add(Convert.planKey(pos));
            }
        });
        return chunks;
        //?} else {
        /*return Set.of();
        *///?}
    }
}
