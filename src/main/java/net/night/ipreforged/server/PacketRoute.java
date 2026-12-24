package net.night.ipreforged.server;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.ChunkPos;

import java.util.AbstractList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.function.Consumer;

/**
 * Many mods keep their blocks up to date with packets of their own, sent to every player tracking a chunk. Players who
 * see that chunk through a portal are added to those loops; what is sent to them meanwhile is marked with the level it
 * is about, because their client would otherwise apply it to the level the player stands in.
 */
public final class PacketRoute {

    private record Route(ServerPlayer player, ServerLevel level) {
    }

    private static final ThreadLocal<Route> CURRENT = new ThreadLocal<>();

    private PacketRoute() {
    }

    public static List<ServerPlayer> withPortalViewers(ServerLevel level, ChunkPos pos, List<ServerPlayer> tracking) {
        if (!level.getServer().isSameThread()) {
            return tracking;
        }
        List<ServerPlayer> viewers = RemoteViews.portalViewers(level, pos);
        return viewers.isEmpty() ? tracking : new Recipients(level, tracking, viewers);
    }

    /** Returns true when the packet was on its way to a portal viewer and has been taken care of. */
    public static boolean redirect(Object connection, Packet<?> packet) {
        Route route = CURRENT.get();
        if (route == null || !(connection instanceof ServerGamePacketListenerImpl game) || game.player != route.player()) {
            return false;
        }
        CURRENT.remove();
        try {
            RemoteViews.forward(route.player(), route.level(), packet);
        } finally {
            CURRENT.set(route);
        }
        return true;
    }

    /** A loop that was left early keeps its last route; no route outlives the tick. */
    static void clear() {
        CURRENT.remove();
    }

    /**
     * Looping over it reaches the portal viewers too. Copies, streams and indexes only know the tracking players: there
     * is no telling when such a caller sends to whom.
     */
    private static final class Recipients extends AbstractList<ServerPlayer> {

        private final ServerLevel level;
        private final List<ServerPlayer> tracking;
        private final List<ServerPlayer> viewers;

        Recipients(ServerLevel level, List<ServerPlayer> tracking, List<ServerPlayer> viewers) {
            this.level = level;
            this.tracking = tracking;
            this.viewers = viewers;
        }

        @Override
        public ServerPlayer get(int index) {
            return tracking.get(index);
        }

        @Override
        public int size() {
            return tracking.size();
        }

        @Override
        public boolean isEmpty() {
            return false;
        }

        @Override
        public Object[] toArray() {
            return tracking.toArray();
        }

        @Override
        public <T> T[] toArray(T[] into) {
            return tracking.toArray(into);
        }

        @Override
        public Spliterator<ServerPlayer> spliterator() {
            return tracking.spliterator();
        }

        @Override
        public void forEach(Consumer<? super ServerPlayer> action) {
            tracking.forEach(action);
            try {
                for (ServerPlayer viewer : viewers) {
                    CURRENT.set(new Route(viewer, level));
                    action.accept(viewer);
                }
            } finally {
                CURRENT.remove();
            }
        }

        @Override
        public Iterator<ServerPlayer> iterator() {
            Iterator<ServerPlayer> near = tracking.iterator();
            Iterator<ServerPlayer> far = viewers.iterator();
            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    CURRENT.remove();
                    return near.hasNext() || far.hasNext();
                }

                @Override
                public ServerPlayer next() {
                    CURRENT.remove();
                    if (near.hasNext()) {
                        return near.next();
                    }
                    if (!far.hasNext()) {
                        throw new NoSuchElementException();
                    }
                    ServerPlayer viewer = far.next();
                    CURRENT.set(new Route(viewer, level));
                    return viewer;
                }
            };
        }
    }
}
