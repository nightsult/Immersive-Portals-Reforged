package net.night.ipreforged.server;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.core.plan.LoadPlan;
import net.night.ipreforged.core.plan.LoadPlanner;
import net.night.ipreforged.core.plan.LoadTracker;
import net.night.ipreforged.core.plan.PortalSource;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
//? if >=1.21.2 {
/*import java.util.function.Supplier;
*///?} else {
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.level.GameRules;
//?}
//? if >=1.21 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
*///?}

final class RemoteViewsImpl {

    static final boolean SUPPORTED = true;

    private static final int PLAN_INTERVAL = 10;
    private static final int SCAN_INTERVAL = 5;
    private static final int TIME_INTERVAL = 20;
    private static final int RETENTION_TICKS = 100;
    private static final int SENDS_PER_TICK = 16;
    private static final int CENTER_MARGIN = 4;
    private static final int WINDOW_RADIUS_CAP = RemoteLevelPayload.MAX_RADIUS;
    private static final int NEAR_RADIUS_CAP = 12;
    private static final int EXIT_AREA_RADIUS = 3;
    private static final int ACTIVE_RADIUS = 2;
    private static final LoadPlanner.Settings SETTINGS = new LoadPlanner.Settings(1, 6, 3, 1100, 8.0);

    //? if >=1.21.2 {
    /*private static Supplier<TicketType> ticket = () -> null;
    private static Supplier<TicketType> activeTicket = () -> null;

    static void bindTicketTypes(Supplier<TicketType> view, Supplier<TicketType> active) {
        ticket = view;
        activeTicket = active;
    }
    *///?} else {
    private static final TicketType<ChunkPos> TICKET =
        TicketType.create("ipreforged_view", Comparator.comparingLong(ChunkPos::toLong), 60);
    //?}

    private static final Map<UUID, Viewer> VIEWERS = new HashMap<>();

    private static final class Viewer {
        final LoadTracker tracker = new LoadTracker(RETENTION_TICKS);
        final Map<String, Set<Long>> wanted = new HashMap<>();
        final Map<String, Set<Long>> sent = new HashMap<>();
        final Map<String, Map<Long, CompletableFuture<?>>> lightWaits = new HashMap<>();
        final Map<String, int[]> announced = new HashMap<>();
        final Map<String, Set<Long>> foci = new HashMap<>();
        final Map<String, Map<Long, Integer>> facades = new HashMap<>();
        final String dimension;
        ServerPlayer player;
        boolean fresh = true;

        Viewer(String dimension) {
            this.dimension = dimension;
        }
    }

    private RemoteViewsImpl() {
    }

    static void tick(MinecraftServer server) {
        SeamlessTravel.watchArrivals(server);
        int now = server.getTickCount();
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            String dim = Convert.dimensionId(player.level().dimension());
            Viewer viewer = VIEWERS.get(player.getUUID());
            if (viewer == null || !viewer.dimension.equals(dim)) {
                viewer = new Viewer(dim);
                VIEWERS.put(player.getUUID(), viewer);
            }
            viewer.player = player;
            if (viewer.fresh || (now + player.getId()) % PLAN_INTERVAL == 0) {
                viewer.fresh = false;
                plan(server, player, viewer, now);
            }
            if ((now + player.getId()) % SCAN_INTERVAL == 0) {
                RemoteEntities.scan(server, player, viewer.dimension, viewer.sent, viewer.foci,
                    Math.min(viewDistance(server, player), NEAR_RADIUS_CAP) * 16);
            }
            if ((now + player.getId()) % TIME_INTERVAL == 0) {
                for (String remote : viewer.announced.keySet()) {
                    ServerLevel level = server.getLevel(Ids.dimension(remote));
                    if (level != null) {
                        sendTime(player, remote, level);
                    }
                }
            }
            sendPending(server, player, viewer);
            if ((now + player.getId()) % PLAN_INTERVAL == 0) {
                FacadeSync.tick(server, player, viewer.sent, viewer.facades);
            }
        }
        VIEWERS.keySet().retainAll(online);
        RemoteEntities.tick(server, online, now);
    }

    static void handOver(ServerPlayer player, String toDim, String fromDim, Set<Long> clientHolds,
                         int centerX, int centerZ, int radius) {
        Viewer viewer = new Viewer(toDim);
        viewer.player = player;
        viewer.sent.put(fromDim, new HashSet<>(clientHolds));
        viewer.announced.put(fromDim, new int[]{centerX, centerZ, radius});
        VIEWERS.put(player.getUUID(), viewer);
        RemoteEntities.handOver(player, toDim, player.level().getServer().getTickCount());
    }

    static List<ServerPlayer> portalViewers(ServerLevel level, ChunkPos pos) {
        if (VIEWERS.isEmpty()) {
            return List.of();
        }
        String dim = Convert.dimensionId(level.dimension());
        long key = Convert.planKey(pos);
        List<ServerPlayer> viewers = null;
        for (Viewer viewer : VIEWERS.values()) {
            Set<Long> sent = viewer.sent.get(dim);
            if (sent != null && viewer.player != null && viewer.player.level() != level && sent.contains(key)) {
                if (viewers == null) {
                    viewers = new ArrayList<>(2);
                }
                viewers.add(viewer.player);
            }
        }
        return viewers == null ? List.of() : viewers;
    }

    @SuppressWarnings("unchecked")
    static void forward(ServerPlayer player, ServerLevel level, Packet<?> packet) {
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> part : bundle.subPackets()) {
                forward(player, level, part);
            }
        } else if (RemotePacketPayload.supports(packet)) {
            send(player, Convert.dimensionId(level.dimension()), (Packet<ClientGamePacketListener>) packet);
        }
    }

    static Set<Long> streamed(ServerPlayer player, String dimension) {
        Viewer viewer = VIEWERS.get(player.getUUID());
        Set<Long> sent = viewer == null ? null : viewer.sent.get(dimension);
        return sent == null ? Set.of() : Set.copyOf(sent);
    }

    private static void sendTime(ServerPlayer player, String dim, ServerLevel level) {
        //? if <1.21.2 {
        send(player, dim, new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(),
            level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)));
        //?}
    }

    static void reset() {
        VIEWERS.clear();
        RemoteEntities.reset();
    }

    private static int viewDistance(MinecraftServer server, ServerPlayer player) {
        int serverDistance = server.getPlayerList().getViewDistance();
        //? if >=1.21 {
        return Math.max(2, Math.min(serverDistance, player.requestedViewDistance()));
        //?} else {
        /*return serverDistance;
        *///?}
    }

    private static void plan(MinecraftServer server, ServerPlayer player, Viewer viewer, int now) {
        int viewDistance = Math.min(viewDistance(server, player), NEAR_RADIUS_CAP);
        LoadPlanner.Viewer v = new LoadPlanner.Viewer(viewer.dimension, Convert.vec(player.getEyePosition()), viewDistance);
        LoadPlan full = LoadPlanner.plan(v, source(server, player), SETTINGS);
        LoadPlan remote = new LoadPlan();
        for (String dim : full.dimensions()) {
            if (dim.equals(viewer.dimension)) {
                continue;
            }
            for (long key : full.chunksOf(dim)) {
                int x = LoadPlan.keyX(key), z = LoadPlan.keyZ(key);
                remote.add(dim, x, z, full.levelOf(dim, x, z), Integer.MAX_VALUE);
            }
        }
        LoadTracker.Delta delta = viewer.tracker.update(remote, now);
        delta.removed().forEach((dim, keys) -> {
            Set<Long> wanted = viewer.wanted.get(dim);
            if (wanted != null) {
                wanted.removeAll(keys);
            }
            Map<Long, CompletableFuture<?>> waits = viewer.lightWaits.get(dim);
            if (waits != null) {
                waits.keySet().removeAll(keys);
            }
            Set<Long> sent = viewer.sent.get(dim);
            for (long key : keys) {
                if (sent != null && sent.remove(key)) {
                    //? if >=1.21 {
                    send(player, dim, new ClientboundForgetLevelChunkPacket(new ChunkPos(LoadPlan.keyX(key), LoadPlan.keyZ(key))));
                    //?} else {
                    /*send(player, dim, new ClientboundForgetLevelChunkPacket(LoadPlan.keyX(key), LoadPlan.keyZ(key)));
                    *///?}
                }
            }
        });
        delta.added().forEach((dim, keys) -> viewer.wanted.computeIfAbsent(dim, d -> new HashSet<>()).addAll(keys));
        viewer.wanted.values().removeIf(Set::isEmpty);
        for (String dim : remote.dimensions()) {
            viewer.foci.put(dim, full.focusesOf(dim));
        }
        viewer.foci.keySet().removeIf(dim -> !viewer.wanted.containsKey(dim));

        for (Map.Entry<String, Set<Long>> e : viewer.wanted.entrySet()) {
            ServerLevel level = server.getLevel(Ids.dimension(e.getKey()));
            if (level == null) {
                continue;
            }
            announce(player, viewer, level, e.getKey(), e.getValue(), full.firstFocus(e.getKey()));
            if (!full.focusesOf(e.getKey()).isEmpty()) {
                level.resetEmptyTime();
            }
            int[] window = viewer.announced.get(e.getKey());
            for (long key : e.getValue()) {
                if (!inWindow(window, key)) {
                    continue;
                }
                int x = LoadPlan.keyX(key);
                int z = LoadPlan.keyZ(key);
                ChunkPos pos = new ChunkPos(x, z);
                int radius = full.nearFocus(e.getKey(), x, z, ACTIVE_RADIUS) ? 2
                    : full.nearFocus(e.getKey(), x, z, EXIT_AREA_RADIUS) ? 1 : 0;
                //? if >=1.21.2 {
                /*TicketType type = radius == 2 && activeTicket.get() != null ? activeTicket.get() : ticket.get();
                if (type != null) {
                    level.getChunkSource().addTicketWithRadius(type, pos, radius);
                }
                *///?} else {
                level.getChunkSource().addRegionTicket(TICKET, pos, radius, pos);
                //?}
            }
        }
    }

    private static void announce(ServerPlayer player, Viewer viewer, ServerLevel level, String dim, Set<Long> keys, Long focus) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (long k : keys) {
            int x = LoadPlan.keyX(k), z = LoadPlan.keyZ(k);
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }
        int[] prev = viewer.announced.get(dim);
        if (prev != null && minX >= prev[0] - prev[2] && maxX <= prev[0] + prev[2]
            && minZ >= prev[1] - prev[2] && maxZ <= prev[1] + prev[2]) {
            return;
        }
        int[] window = window(keys, minX, maxX, minZ, maxZ, focus, prev);
        if (prev != null && prev[0] == window[0] && prev[1] == window[1] && prev[2] == window[2]) {
            return;
        }
        viewer.announced.put(dim, window);
        Set<Long> sent = viewer.sent.get(dim);
        if (sent != null) {
            sent.removeIf(k -> !inWindow(window, k));
        }
        RemoteLevelPayload payload = new RemoteLevelPayload(dim, Convert.dimensionTypeId(level), level.isFlat(),
            window[0], window[1], window[2], level.getSeaLevel());
        //? if >=1.21 {
        player.connection.send(new ClientboundCustomPayloadPacket(payload));
        //?} else {
        /*sendRaw(player, RemoteLevelPayload.ID, payload::write);
        *///?}
        sendTime(player, dim, level);
    }

    private static int[] window(Set<Long> keys, int minX, int maxX, int minZ, int maxZ, Long focus, int[] prev) {
        int cx = (minX + maxX) >> 1;
        int cz = (minZ + maxZ) >> 1;
        int half = Math.max(maxX - cx, maxZ - cz) + CENTER_MARGIN;
        if (half > WINDOW_RADIUS_CAP && focus != null) {
            if (inWindow(prev, focus)) {
                return prev;
            }
            int fx = LoadPlan.keyX(focus), fz = LoadPlan.keyZ(focus);
            int reach = WINDOW_RADIUS_CAP - CENTER_MARGIN;
            minX = minZ = Integer.MAX_VALUE;
            maxX = maxZ = Integer.MIN_VALUE;
            for (long k : keys) {
                int x = LoadPlan.keyX(k), z = LoadPlan.keyZ(k);
                if (Math.abs(x - fx) <= reach && Math.abs(z - fz) <= reach) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                }
            }
            if (minX > maxX) {
                return new int[]{fx, fz, WINDOW_RADIUS_CAP};
            }
            cx = (minX + maxX) >> 1;
            cz = (minZ + maxZ) >> 1;
            half = Math.max(maxX - cx, maxZ - cz) + CENTER_MARGIN;
        }
        return new int[]{cx, cz, Math.max(2, Math.min(WINDOW_RADIUS_CAP, half))};
    }

    private static boolean inWindow(int[] window, long key) {
        return window != null && Math.abs(LoadPlan.keyX(key) - window[0]) <= window[2]
            && Math.abs(LoadPlan.keyZ(key) - window[1]) <= window[2];
    }

    private static void sendPending(MinecraftServer server, ServerPlayer player, Viewer viewer) {
        int budget = SENDS_PER_TICK;
        for (Map.Entry<String, Set<Long>> e : viewer.wanted.entrySet()) {
            String dim = e.getKey();
            if (!viewer.announced.containsKey(dim)) {
                continue;
            }
            ServerLevel level = server.getLevel(Ids.dimension(dim));
            if (level == null) {
                continue;
            }
            Set<Long> sent = viewer.sent.computeIfAbsent(dim, d -> new HashSet<>());
            int[] window = viewer.announced.get(dim);
            List<Long> pending = new ArrayList<>();
            for (long key : e.getValue()) {
                if (!sent.contains(key) && inWindow(window, key)) {
                    pending.add(key);
                }
            }
            if (pending.isEmpty()) {
                continue;
            }
            pending.sort(Comparator.comparingLong(k -> {
                long dx = LoadPlan.keyX(k) - window[0];
                long dz = LoadPlan.keyZ(k) - window[1];
                return dx * dx + dz * dz;
            }));
            Map<Long, CompletableFuture<?>> waits = viewer.lightWaits.computeIfAbsent(dim, d -> new HashMap<>());
            for (long key : pending) {
                if (budget <= 0) {
                    return;
                }
                LevelChunk chunk = level.getChunkSource().getChunkNow(LoadPlan.keyX(key), LoadPlan.keyZ(key));
                if (chunk == null) {
                    continue;
                }
                // The game only notes block changes of ticking chunks: what changes before that would never be sent.
                if (nearExit(viewer.foci.get(dim), key) && !ticking(level, chunk)) {
                    continue;
                }
                if (!lightSettled(level, waits, key)) {
                    continue;
                }
                send(player, dim, new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
                sent.add(key);
                budget--;
            }
        }
    }

    private static boolean nearExit(Set<Long> foci, long key) {
        if (foci != null) {
            for (long focus : foci) {
                if (Math.max(Math.abs(LoadPlan.keyX(focus) - LoadPlan.keyX(key)),
                    Math.abs(LoadPlan.keyZ(focus) - LoadPlan.keyZ(key))) <= EXIT_AREA_RADIUS) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean ticking(ServerLevel level, LevelChunk chunk) {
        //? if >=26.1 {
        /*return level.getChunkSource().isPositionTicking(chunk.getPos().pack());
        *///?} else {
        return level.getChunkSource().isPositionTicking(chunk.getPos().toLong());
        //?}
    }

    private static boolean lightSettled(ServerLevel level, Map<Long, CompletableFuture<?>> waits, long key) {
        //? if >=1.21 {
        CompletableFuture<?> wait = waits.get(key);
        if (wait == null) {
            wait = level.getChunkSource().getLightEngine().waitForPendingTasks(LoadPlan.keyX(key), LoadPlan.keyZ(key));
            waits.put(key, wait);
        }
        if (!wait.isDone()) {
            return false;
        }
        waits.remove(key);
        //?}
        return true;
    }

    static void send(ServerPlayer player, String dim, Packet<ClientGamePacketListener> packet) {
        //? if >=1.21 {
        RemotePacketPayload payload = new RemotePacketPayload(dim, packet);
        if (Reforged.DIAGNOSTICS) {
            payload = RemotePacketPayload.roundTrip(payload, player.registryAccess());
        }
        player.connection.send(new ClientboundCustomPayloadPacket(payload));
        //?} else {
        /*sendRaw(player, RemotePacketPayload.ID, new RemotePacketPayload(dim, packet)::write);
        *///?}
    }

    //? if =1.20.1 {
    /*private static final int MAX_PAYLOAD_BYTES = 1048576;
    private static boolean warnedOversized;

    private static void sendRaw(ServerPlayer player, ResourceLocation channel, Consumer<FriendlyByteBuf> writer) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        writer.accept(buf);
        if (buf.writerIndex() > MAX_PAYLOAD_BYTES) {
            if (!warnedOversized) {
                warnedOversized = true;
                Reforged.LOG.warn("Skipping a remote chunk too large for a custom payload ({} bytes)", buf.writerIndex());
            }
            buf.release();
            return;
        }
        player.connection.send(new ClientboundCustomPayloadPacket(channel, buf));
    }
    *///?}

    private static PortalSource source(MinecraftServer server, ServerPlayer player) {
        return (dimension, area) -> {
            ServerLevel level = server.getLevel(Ids.dimension(dimension));
            if (level == null) {
                return List.of();
            }
            List<PortalSnapshot> out = new ArrayList<>();
            for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, Convert.box(area))) {
                PortalSnapshot s = portal.snapshot();
                UUID owner = portal.spec() == null ? null : portal.spec().owner();
                if (s != null && (owner == null || owner.equals(player.getUUID()))) {
                    out.add(s);
                }
            }
            return out;
        };
    }
}
