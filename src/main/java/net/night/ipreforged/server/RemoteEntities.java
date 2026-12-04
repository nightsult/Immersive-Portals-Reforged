package net.night.ipreforged.server;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.core.plan.LoadPlan;
import net.night.ipreforged.mixin.ChunkMapAccess;
import net.night.ipreforged.mixin.TrackedEntityAccess;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

final class RemoteEntities {

    private static final int UNPAIR_MARGIN = 16;
    private static final int ARRIVAL_SWEEP_DELAY = 20;

    private static final class Pairings {
        ServerPlayer player;
        final Map<String, IntSet> byDimension = new HashMap<>();

        Pairings(ServerPlayer player) {
            this.player = player;
        }
    }

    private record Watcher(UUID viewer, String dimension) {
    }

    private record Arrival(UUID viewer, String dimension, IntSet ids, int due) {
    }

    private static final Map<UUID, Pairings> PAIRED = new HashMap<>();
    private static final Int2ObjectMap<List<Watcher>> WATCHERS = new Int2ObjectOpenHashMap<>();
    private static final List<Arrival> ARRIVALS = new ArrayList<>();

    static RemoteViews.PairingSender pairing = (entity, player, out) -> entity.sendPairingData(player, out::accept);

    private RemoteEntities() {
    }

    static void scan(MinecraftServer server, ServerPlayer player, String ownDimension, Map<String, Set<Long>> sent,
                     Map<String, Set<Long>> foci, int viewBlocks) {
        UUID uuid = player.getUUID();
        Pairings pairings = PAIRED.get(uuid);
        if (pairings == null) {
            if (foci.isEmpty()) {
                return;
            }
            pairings = new Pairings(player);
            PAIRED.put(uuid, pairings);
        }
        pairings.player = player;
        IntSet own = pairings.byDimension.remove(ownDimension);
        if (own != null) {
            forget(uuid, ownDimension, own);
        }
        Iterator<Map.Entry<String, IntSet>> it = pairings.byDimension.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, IntSet> e = it.next();
            if (!foci.containsKey(e.getKey())) {
                unpair(player, e.getKey(), e.getValue());
                it.remove();
            }
        }
        for (Map.Entry<String, Set<Long>> e : foci.entrySet()) {
            String dim = e.getKey();
            if (dim.equals(ownDimension)) {
                continue;
            }
            ServerLevel level = server.getLevel(Ids.dimension(dim));
            Set<Long> chunks = sent.get(dim);
            IntSet ids = pairings.byDimension.computeIfAbsent(dim, d -> new IntOpenHashSet());
            IntSet keep = new IntOpenHashSet();
            if (level != null && chunks != null && !chunks.isEmpty() && !e.getValue().isEmpty()) {
                for (Object value : ((ChunkMapAccess) level.getChunkSource().chunkMap).ipreforged$entityMap().values()) {
                    TrackedEntityAccess tracked = (TrackedEntityAccess) value;
                    Entity entity = tracked.ipreforged$entity();
                    boolean paired = ids.contains(entity.getId());
                    if (!visible(entity, tracked, player, chunks, e.getValue(), viewBlocks, paired ? UNPAIR_MARGIN : 0)) {
                        continue;
                    }
                    keep.add(entity.getId());
                    if (!paired) {
                        pair(player, dim, tracked, ids);
                    }
                }
            }
            IntList gone = new IntArrayList();
            for (IntIterator ii = ids.iterator(); ii.hasNext(); ) {
                int id = ii.nextInt();
                if (!keep.contains(id)) {
                    gone.add(id);
                }
            }
            if (!gone.isEmpty()) {
                ids.removeAll(gone);
                unpair(player, dim, gone);
            }
        }
        pairings.byDimension.values().removeIf(IntSet::isEmpty);
        if (pairings.byDimension.isEmpty()) {
            PAIRED.remove(uuid);
        }
    }

    private static boolean visible(Entity entity, TrackedEntityAccess tracked, ServerPlayer player, Set<Long> chunks,
                                   Set<Long> foci, int viewBlocks, int margin) {
        if (entity.isRemoved() || entity instanceof PortalEntity) {
            return false;
        }
        if (!chunks.contains(LoadPlan.key(entity.getBlockX() >> 4, entity.getBlockZ() >> 4))) {
            return false;
        }
        double range = Math.min(tracked.ipreforged$range(), viewBlocks) + margin;
        double limit = range * range;
        boolean near = false;
        for (long focus : foci) {
            double dx = entity.getX() - (LoadPlan.keyX(focus) * 16 + 8);
            double dz = entity.getZ() - (LoadPlan.keyZ(focus) * 16 + 8);
            if (dx * dx + dz * dz <= limit) {
                near = true;
                break;
            }
        }
        return near && entity.broadcastToPlayer(player);
    }

    private static void pair(ServerPlayer player, String dim, TrackedEntityAccess tracked, IntSet ids) {
        int id = tracked.ipreforged$entity().getId();
        // One bundle, like vanilla: a dropped item ticked before its data arrives has no stack and discards itself.
        List<Packet<?>> packets = new ArrayList<>();
        pairing.send(tracked.ipreforged$serverEntity(), player, packet -> collect(packet, packets));
        send(player, dim, packets);
        ids.add(id);
        WATCHERS.computeIfAbsent(id, k -> new ArrayList<>(2)).add(new Watcher(player.getUUID(), dim));
    }

    private static void unpair(ServerPlayer player, String dim, IntSet ids) {
        if (!ids.isEmpty()) {
            unpair(player, dim, new IntArrayList(ids));
        }
    }

    private static void unpair(ServerPlayer player, String dim, IntList ids) {
        RemoteViewsImpl.send(player, dim, new ClientboundRemoveEntitiesPacket(ids));
        forget(player.getUUID(), dim, ids);
    }

    private static void forget(UUID viewer, String dim, Iterable<Integer> ids) {
        for (int id : ids) {
            List<Watcher> watchers = WATCHERS.get(id);
            if (watchers != null) {
                watchers.removeIf(w -> w.viewer().equals(viewer) && w.dimension().equals(dim));
                if (watchers.isEmpty()) {
                    WATCHERS.remove(id);
                }
            }
        }
    }

    private static void forward(ServerPlayer player, String dim, Packet<?> packet) {
        List<Packet<?>> packets = new ArrayList<>(1);
        collect(packet, packets);
        send(player, dim, packets);
    }

    private static void collect(Packet<?> packet, List<Packet<?>> out) {
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> part : bundle.subPackets()) {
                collect(part, out);
            }
        } else if (RemotePacketPayload.supports(packet)) {
            out.add(packet);
        }
    }

    @SuppressWarnings("unchecked")
    private static void send(ServerPlayer player, String dim, List<Packet<?>> packets) {
        if (packets.size() == 1) {
            RemoteViewsImpl.send(player, dim, (Packet<ClientGamePacketListener>) packets.get(0));
        } else if (!packets.isEmpty()) {
            RemoteViewsImpl.send(player, dim, RemotePacketPayload.bundle(packets));
        }
    }

    static void relay(Entity entity, Packet<?> packet, Predicate<ServerPlayer> filter) {
        if (WATCHERS.isEmpty()) {
            return;
        }
        List<Watcher> watchers = WATCHERS.get(entity.getId());
        if (watchers == null) {
            return;
        }
        for (int i = 0; i < watchers.size(); i++) {
            Watcher w = watchers.get(i);
            Pairings pairings = PAIRED.get(w.viewer());
            if (pairings == null) {
                continue;
            }
            ServerPlayer viewer = pairings.player;
            if (viewer.level() != entity.level() && (filter == null || filter.test(viewer))) {
                forward(viewer, w.dimension(), packet);
            }
        }
    }

    static void removed(Entity entity) {
        if (WATCHERS.isEmpty()) {
            return;
        }
        List<Watcher> watchers = WATCHERS.remove(entity.getId());
        if (watchers == null) {
            return;
        }
        for (Watcher w : watchers) {
            Pairings pairings = PAIRED.get(w.viewer());
            if (pairings == null) {
                continue;
            }
            IntSet ids = pairings.byDimension.get(w.dimension());
            if (ids != null) {
                ids.remove(entity.getId());
            }
            if (pairings.player.level() != entity.level()) {
                RemoteViewsImpl.send(pairings.player, w.dimension(), new ClientboundRemoveEntitiesPacket(entity.getId()));
            }
        }
    }

    static void handOver(ServerPlayer player, String toDim, int now) {
        Pairings pairings = PAIRED.get(player.getUUID());
        IntSet arrived = pairings == null ? null : pairings.byDimension.remove(toDim);
        if (arrived != null && !arrived.isEmpty()) {
            forget(player.getUUID(), toDim, arrived);
            ARRIVALS.add(new Arrival(player.getUUID(), toDim, arrived, now + ARRIVAL_SWEEP_DELAY));
        }
    }

    static void tick(MinecraftServer server, Set<UUID> online, int now) {
        if (!ARRIVALS.isEmpty()) {
            List<Arrival> due = new ArrayList<>();
            ARRIVALS.removeIf(a -> {
                if (now < a.due()) {
                    return false;
                }
                due.add(a);
                return true;
            });
            for (Arrival a : due) {
                ServerPlayer player = server.getPlayerList().getPlayer(a.viewer());
                if (player != null) {
                    sweep(player, a);
                }
            }
        }
        if (!PAIRED.isEmpty() && !online.containsAll(PAIRED.keySet())) {
            Iterator<Map.Entry<UUID, Pairings>> it = PAIRED.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Pairings> e = it.next();
                if (!online.contains(e.getKey())) {
                    e.getValue().byDimension.forEach((dim, ids) -> forget(e.getKey(), dim, ids));
                    it.remove();
                }
            }
        }
    }

    private static void sweep(ServerPlayer player, Arrival a) {
        IntList stale = new IntArrayList();
        if (Convert.dimensionId(player.level().dimension()).equals(a.dimension())) {
            ServerLevel level = (ServerLevel) player.level();
            Int2ObjectMap<?> tracked = ((ChunkMapAccess) level.getChunkSource().chunkMap).ipreforged$entityMap();
            for (IntIterator it = a.ids().iterator(); it.hasNext(); ) {
                int id = it.nextInt();
                Object t = tracked.get(id);
                if (t == null || !((TrackedEntityAccess) t).ipreforged$seenBy().contains(player.connection)) {
                    stale.add(id);
                }
            }
            if (!stale.isEmpty()) {
                player.connection.send(new ClientboundRemoveEntitiesPacket(stale));
            }
            return;
        }
        Pairings pairings = PAIRED.get(player.getUUID());
        IntSet current = pairings == null ? null : pairings.byDimension.get(a.dimension());
        for (IntIterator it = a.ids().iterator(); it.hasNext(); ) {
            int id = it.nextInt();
            if (current == null || !current.contains(id)) {
                stale.add(id);
            }
        }
        if (!stale.isEmpty()) {
            RemoteViewsImpl.send(player, a.dimension(), new ClientboundRemoveEntitiesPacket(stale));
        }
    }

    static void reset() {
        PAIRED.clear();
        WATCHERS.clear();
        ARRIVALS.clear();
    }
}
