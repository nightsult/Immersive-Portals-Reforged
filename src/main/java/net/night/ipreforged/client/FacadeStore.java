package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.remote.RemoteEntry;
import net.night.ipreforged.api.remote.RemoteSide;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.view.RemoteLevelManager;
import io.netty.buffer.Unpooled;

import java.lang.reflect.Constructor;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cable Facades keeps the facades it knows by position alone, for one level. A portal shows a second one, so its
 * two maps are swapped for one pair per dimension; which pair is used follows the level being drawn or built.
 */
public final class FacadeStore {

    private static final Map<ResourceKey<Level>, Map<Object, Object>> BLOCKS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<Object, Object>> CHUNKS = new ConcurrentHashMap<>();
    private static final Map<Object, Object> ANY_BLOCKS = new AnyLevel(BLOCKS);
    private static final Map<Object, Object> ANY_CHUNKS = new AnyLevel(CHUNKS);
    private static final ThreadLocal<ResourceKey<Level>> BUILDING = new ThreadLocal<>();

    private static volatile Constructor<?> facadeData;
    private static boolean failed;

    private FacadeStore() {
    }

    public static Map<?, ?> blocks() {
        ResourceKey<Level> level = level();
        return level == null ? ANY_BLOCKS : BLOCKS.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
    }

    public static Map<?, ?> chunks() {
        ResourceKey<Level> level = level();
        return level == null ? ANY_CHUNKS : CHUNKS.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
    }

    private static ResourceKey<Level> level() {
        ResourceKey<Level> building = BUILDING.get();
        if (building != null) {
            return building;
        }
        // Blocks already ask for this while they are registered, before the client exists.
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        return level != null && mc.isSameThread() ? level.dimension() : null;
    }

    /** Runs a chunk build for a known level; a null level leaves the choice as it was. */
    public static void building(Level level, Runnable work) {
        ResourceKey<Level> before = BUILDING.get();
        if (level != null) {
            BUILDING.set(level.dimension());
        }
        try {
            work.run();
        } finally {
            if (before == null) {
                BUILDING.remove();
            } else {
                BUILDING.set(before);
            }
        }
    }

    /** The integrated server's thread asks for this too when a player changes dimension: nothing to forget then. */
    public static void clear() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.isSameThread()) {
            BLOCKS.clear();
            CHUNKS.clear();
        }
    }

    /** Forgets the levels this client no longer holds. */
    public static void tick(ClientLevel main) {
        if (BLOCKS.isEmpty() && CHUNKS.isEmpty()) {
            return;
        }
        if (main == null) {
            clear();
            return;
        }
        Set<ResourceKey<Level>> gone = new HashSet<>(BLOCKS.keySet());
        gone.addAll(CHUNKS.keySet());
        for (ResourceKey<Level> level : gone) {
            if (level != main.dimension() && RemoteLevelManager.get(Convert.dimensionId(level)) == null) {
                BLOCKS.remove(level);
                CHUNKS.remove(level);
            }
        }
    }

    /** What the server says the facades of one chunk are, in whichever level the client holds it. */
    @RemoteEntry(RemoteSide.CLIENT)
    public static void receive(String dimension, int chunkX, int chunkZ, byte[] facades) {
        ClientLevel level = RemoteLevelManager.level(dimension);
        if (level == null || failed) {
            return;
        }
        ResourceKey<Level> key = Ids.dimension(dimension);
        Map<Object, Object> blocks = BLOCKS.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        Map<Object, Object> chunks = CHUNKS.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
        Set<SectionPos> changed = new HashSet<>();
        if (chunks.remove(new ChunkPos(chunkX, chunkZ)) instanceof List<?> old) {
            for (Object pos : old) {
                blocks.remove(pos);
                changed.add(SectionPos.of((BlockPos) pos));
            }
        }
        List<BlockPos> positions = new ArrayList<>();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(facades));
        try {
            int count = buf.readVarInt();
            for (int i = 0; i < count; i++) {
                BlockPos pos = buf.readBlockPos();
                Object type = Ids.parse(buf.readUtf(256));
                BlockState full = readState(buf);
                EnumMap<Direction, BlockState> sides = null;
                for (int n = buf.readByte(); n > 0; n--) {
                    sides = sides == null ? new EnumMap<>(Direction.class) : sides;
                    Direction side = buf.readEnum(Direction.class);
                    sides.put(side, readState(buf));
                }
                blocks.put(pos, facade(type, full, sides));
                positions.add(pos);
                changed.add(SectionPos.of(pos));
            }
        } catch (ReflectiveOperationException e) {
            failed = true;
            Reforged.LOG.warn("This version of Cable Facades is not understood: its facades do not show through portals", e);
        }
        if (!positions.isEmpty()) {
            chunks.put(new ChunkPos(chunkX, chunkZ), positions);
        }
        for (SectionPos section : changed) {
            level.setSectionDirtyWithNeighbors(section.x(), section.y(), section.z());
        }
    }

    private static BlockState readState(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        return id == 0 ? null : Block.stateById(id - 1);
    }

    private static Object facade(Object type, BlockState full, EnumMap<Direction, BlockState> sides) throws ReflectiveOperationException {
        Constructor<?> made = facadeData;
        if (made == null) {
            Class<?> owner = Class.forName("com.portingdeadmods.cable_facades.data.FacadeData");
            made = owner.getConstructor(type.getClass(), BlockState.class, EnumMap.class);
            facadeData = made;
        }
        return made.newInstance(type, full, sides);
    }

    /** For a thread that does not say which level it works on: looks a position up in all of them. */
    private static final class AnyLevel extends AbstractMap<Object, Object> {

        private final Map<ResourceKey<Level>, Map<Object, Object>> all;

        AnyLevel(Map<ResourceKey<Level>, Map<Object, Object>> all) {
            this.all = all;
        }

        private Map<Object, Object> main() {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc == null ? null : mc.level;
            Map<Object, Object> map = level == null ? null : all.get(level.dimension());
            return map == null ? Map.of() : map;
        }

        @Override
        public Object get(Object key) {
            Object found = main().get(key);
            if (found == null) {
                for (Map<Object, Object> map : all.values()) {
                    found = map.get(key);
                    if (found != null) {
                        break;
                    }
                }
            }
            return found;
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public boolean isEmpty() {
            return main().isEmpty();
        }

        @Override
        public Set<Entry<Object, Object>> entrySet() {
            return main().entrySet();
        }
    }
}
