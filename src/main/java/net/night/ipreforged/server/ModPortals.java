package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.frame.BlockKind;
import net.night.ipreforged.core.frame.BlockLookup;
import net.night.ipreforged.core.frame.FrameScan;
import net.night.ipreforged.core.frame.FrameScanner;
import net.night.ipreforged.core.frame.FrameTemplate;
import net.night.ipreforged.core.frame.PlaneAxis;
import net.night.ipreforged.core.portal.DimensionGuess;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.platform.Platforms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
//? if >=1.21 {
import net.minecraft.world.level.block.Portal;
//?}

/**
 * Turns a portal that another mod lights next to a player into a see-through one: same opening, same frame, and the
 * dimension that mod's portal leads to. When anything does not fit, the mod's own portal stays untouched.
 */
public final class ModPortals {

    static final int FLAGS = NetherPortalHandler.GATE_FLAGS | PortalFlags.ANY_FRAME;

    private static final String OVERWORLD = "minecraft:overworld";
    private static final double PLAYER_RANGE = 24.0;
    private static final Rule STORED = new Rule(null, null);

    private static final Map<String, Rule> KNOWN = Map.ofEntries(
        Map.entry("twilightforest:twilight_portal", new Rule("twilightforest:twilight_forest", OVERWORLD)),
        Map.entry("aether:aether_portal", new Rule("aether:the_aether", OVERWORLD)),
        Map.entry("undergarden:undergarden_portal", new Rule("undergarden:undergarden", OVERWORLD)),
        Map.entry("eternal_starlight:starlight_portal", new Rule("eternal_starlight:starlight", OVERWORLD)),
        Map.entry("customnetherportals:horizontal_nether_portal", new Rule("minecraft:the_nether", OVERWORLD)),
        Map.entry("divinerpg:wildwood_portal", new Rule("divinerpg:wildwood", "divinerpg:eden")),
        Map.entry("divinerpg:apalachia_portal", new Rule("divinerpg:apalachia", "divinerpg:wildwood")),
        Map.entry("divinerpg:skythern_portal", new Rule("divinerpg:skythern", "divinerpg:apalachia")),
        Map.entry("divinerpg:mortum_portal", new Rule("divinerpg:mortum", "divinerpg:skythern")),
        Map.entry("infinity:neither_portal", STORED)
    );

    private static final Pattern STORED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern STORED_NUMBER = Pattern.compile("[Dd]imension\"?:\\s*(-?\\d+)");

    /** What came of turning one portal into a see-through one. */
    public enum Outcome {
        DONE, NO_PORTAL, NO_DESTINATION, NO_FRAME, ALREADY, FAILED
    }

    /** The dimension behind the portal and where it leads from inside that dimension. */
    private record Rule(String dimension, String home) {
    }

    private record Placed(ServerLevel level, BlockPos pos) {
    }

    private static final Set<Placed> PLACED = new LinkedHashSet<>();
    /** Portals whose dimension does not exist yet: Infinite Dimensions creates it late, or only when a key is used. */
    private static final Set<Placed> WAITING = new LinkedHashSet<>();
    private static final int RETRY_TICKS = 20;
    private static int ticks;
    private static volatile Map<Block, Rule> rules;

    private ModPortals() {
    }

    public static void onPlaced(ServerLevel level, BlockPos pos, BlockState state, BlockState before) {
        Map<Block, Rule> known = rules;
        if (known == null) {
            known = findRules(level.getServer(), false);
            rules = known;
        }
        if (known.isEmpty() || !known.containsKey(state.getBlock()) || before.is(state.getBlock())) {
            return;
        }
        // Exits that the other mod builds on the far side appear before anyone is there: those are not ours to change.
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < PLAYER_RANGE * PLAYER_RANGE) {
                synchronized (PLACED) {
                    PLACED.add(new Placed(level, pos.immutable()));
                }
                return;
            }
        }
    }

    public static void tick(MinecraftServer server) {
        List<Placed> batch;
        synchronized (PLACED) {
            if (!WAITING.isEmpty() && ++ticks % RETRY_TICKS == 0) {
                PLACED.addAll(WAITING);
                WAITING.clear();
            }
            if (PLACED.isEmpty()) {
                return;
            }
            batch = new ArrayList<>(PLACED);
            PLACED.clear();
        }
        for (Placed placed : batch) {
            try {
                Map<Block, Rule> known = rules;
                Rule rule = known == null ? null : known.get(placed.level().getBlockState(placed.pos()).getBlock());
                if (rule == null || !placed.level().hasChunkAt(placed.pos())) {
                    continue;
                }
                ServerLevel target = destination(server, placed.level(), placed.pos(), rule);
                if (target == null && rule == STORED) {
                    synchronized (PLACED) {
                        WAITING.add(placed);
                    }
                    continue;
                }
                Outcome outcome = adopt(placed.level(), placed.pos(), target);
                if (outcome != Outcome.DONE) {
                    Reforged.LOG.debug("Leaving the portal at {} alone: {}", placed.pos(), outcome);
                }
            } catch (RuntimeException | LinkageError e) {
                Reforged.LOG.error("Could not take over the portal at {} in {}; it stays as it was", placed.pos(),
                    Convert.dimensionId(placed.level().dimension()), e);
                Reforged.PROFILER.reportError("gates", e);
            }
        }
    }

    public static void reset() {
        synchronized (PLACED) {
            PLACED.clear();
            WAITING.clear();
        }
        rules = null;
        PortalConfig.forget();
    }

    /**
     * Turns a portal that already stands into a see-through one.
     *
     * @param target where it leads, or null for where its own mod has it lead
     */
    public static Outcome convert(ServerLevel level, BlockPos pos, ServerLevel target) {
        BlockState state = level.getBlockState(pos);
        if (!convertible(state)) {
            return Outcome.NO_PORTAL;
        }
        if (target == null) {
            Rule rule = findRules(level.getServer(), true).get(state.getBlock());
            target = rule == null ? null : destination(level.getServer(), level, pos, rule);
        }
        return adopt(level, pos, target);
    }

    /** Portal blocks that fill a frame. Those of the End are something else: one has no frame of its own to keep. */
    public static boolean convertible(BlockState state) {
        String id = blockId(state.getBlock());
        if (state.isAir() || id.startsWith(Reforged.MOD_ID + ":") || id.equals("minecraft:end_portal") || id.equals("minecraft:end_gateway")) {
            return false;
        }
        return named().containsKey(id) || id.contains("portal") && isPortal(state.getBlock());
    }

    /** Blocks whose portals become see-through when lit, and where they lead. */
    public static Map<String, String> known(MinecraftServer server) {
        Map<String, String> out = new TreeMap<>();
        findRules(server, false).forEach((block, rule) -> out.put(blockId(block), rule == STORED ? null : rule.dimension()));
        return out;
    }

    /** Ids to offer for a command: everything that looks like another mod's portal. */
    public static List<String> candidates() {
        List<String> out = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!blockId(block).startsWith("minecraft:") && convertible(block.defaultBlockState())) {
                out.add(blockId(block));
            }
        }
        return out;
    }

    /** Returns whether the change was also written to the settings file. */
    public static boolean add(String block, String dimension, String home) {
        PortalConfig config = PortalConfig.get();
        config.extraPortalBlocks.removeIf(e -> e.block.equals(block));
        config.ignoredPortalBlocks.remove(block);
        PortalConfig.Entry entry = new PortalConfig.Entry();
        entry.block = block;
        entry.dimension = dimension;
        entry.home = home;
        config.extraPortalBlocks.add(entry);
        rules = null;
        return config.save();
    }

    /** From now on the portals of this block stay as their own mod makes them. */
    public static boolean remove(String block) {
        PortalConfig config = PortalConfig.get();
        config.extraPortalBlocks.removeIf(e -> e.block.equals(block));
        if (!config.ignoredPortalBlocks.contains(block)) {
            config.ignoredPortalBlocks.add(block);
        }
        rules = null;
        return config.save();
    }

    private static Outcome adopt(ServerLevel level, BlockPos pos, ServerLevel target) {
        BlockState state = level.getBlockState(pos);
        String id = blockId(state.getBlock());
        if (target == null || target == level) {
            return Outcome.NO_DESTINATION;
        }
        FrameScan scan = scan(level, pos, state, id);
        if (scan == null) {
            return Outcome.NO_FRAME;
        }
        if (NetherPortalHandler.holdsPortal(level, scan)) {
            return Outcome.ALREADY;
        }
        BlockState frame = frameOf(level, scan);
        if (frame == null) {
            return Outcome.NO_FRAME;
        }
        // An obsidian frame with the vanilla block in it is what the mod lights by itself, so it is treated the same.
        boolean vanilla = state.is(Blocks.NETHER_PORTAL) && frame.is(Blocks.OBSIDIAN);
        if (GateOpener.open(level, target, scan, frame, vanilla ? NetherPortalHandler.GATE_FLAGS : FLAGS) == null) {
            return Outcome.FAILED;
        }
        BlockState light = ReforgedContent.portalLight().defaultBlockState();
        for (BlockPos cell : cells(scan, false)) {
            level.setBlock(cell, light, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        Reforged.LOG.info("Took over {} at {}: it now shows {}", id, pos, Convert.dimensionId(target.dimension()));
        return Outcome.DONE;
    }

    private static ServerLevel destination(MinecraftServer server, ServerLevel level, BlockPos pos, Rule rule) {
        if (rule == STORED) {
            return storedDestination(server, level, pos);
        }
        String here = Convert.dimensionId(level.dimension());
        String there = here.equals(rule.dimension()) ? rule.home() : rule.dimension();
        return server.getLevel(Ids.dimension(there));
    }

    /** Portals that keep their destination in a block entity: take the first dimension named there that exists. */
    private static ServerLevel storedDestination(MinecraftServer server, ServerLevel level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) {
            return null;
        }
        //? if >=1.21 {
        CompoundTag tag = entity.saveWithoutMetadata(level.registryAccess());
        //?} else {
        /*CompoundTag tag = entity.saveWithoutMetadata();
        *///?}
        String text = tag.toString();
        Matcher ids = STORED_ID.matcher(text);
        while (ids.find()) {
            ServerLevel found = server.getLevel(Ids.dimension(ids.group()));
            if (found != null && found != level) {
                return found;
            }
        }
        Matcher number = STORED_NUMBER.matcher(text);
        if (number.find()) {
            String namespace = blockId(level.getBlockState(pos).getBlock()).split(":")[0] + ":";
            for (ResourceKey<Level> key : server.levelKeys()) {
                String id = Convert.dimensionId(key);
                if (id.startsWith(namespace) && id.endsWith("_" + number.group(1))) {
                    return server.getLevel(key);
                }
            }
        }
        return null;
    }

    private static FrameScan scan(ServerLevel level, BlockPos pos, BlockState state, String id) {
        Block portal = state.getBlock();
        BlockLookup lookup = (x, y, z) -> {
            BlockState at = level.getBlockState(new BlockPos(x, y, z));
            return at.is(portal) ? BlockKind.OPEN : at.isAir() ? BlockKind.SOLID : BlockKind.FRAME;
        };
        List<PlaneAxis> axes;
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS) && !id.contains("horizontal")) {
            axes = List.of(state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? PlaneAxis.Z : PlaneAxis.X);
        } else {
            axes = List.of(PlaneAxis.Y, PlaneAxis.Z, PlaneAxis.X);
        }
        FrameScan best = null;
        for (PlaneAxis axis : axes) {
            Optional<FrameScan> found = FrameScanner.scan(lookup, pos.getX(), pos.getY(), pos.getZ(), axis,
                NetherPortalHandler.LIMITS);
            if (found.isPresent() && (best == null || found.get().interior().count() > best.interior().count())) {
                best = found.get();
            }
        }
        return best;
    }

    /** The block most of the frame is made of. */
    private static BlockState frameOf(ServerLevel level, FrameScan scan) {
        Map<Block, Integer> count = new HashMap<>();
        Block best = null;
        for (BlockPos cell : cells(scan, true)) {
            BlockState state = level.getBlockState(cell);
            if (state.isAir() || state.getCollisionShape(level, cell).isEmpty()) {
                continue;
            }
            int n = count.merge(state.getBlock(), 1, Integer::sum);
            if (best == null || n > count.get(best)) {
                best = state.getBlock();
            }
        }
        return best == null ? null : best.defaultBlockState();
    }

    private static List<BlockPos> cells(FrameScan scan, boolean frame) {
        PlaneAxis axis = scan.axis();
        List<BlockPos> out = new ArrayList<>();
        FrameTemplate.CellVisitor visitor = (a, b) -> {
            int ca = scan.minA() + a;
            int cb = scan.minB() + b;
            out.add(new BlockPos(axis.worldX(ca, cb, scan.plane()), axis.worldY(ca, cb, scan.plane()),
                axis.worldZ(ca, cb, scan.plane())));
        };
        FrameTemplate template = FrameTemplate.of(scan, false);
        if (frame) {
            template.forEachFrameCell(visitor);
        } else {
            template.forEachInteriorCell(visitor);
        }
        return out;
    }

    private static Map<String, Rule> named() {
        Map<String, Rule> named = new HashMap<>(KNOWN);
        named.put("minecraft:nether_portal", new Rule("minecraft:the_nether", OVERWORLD));
        for (PortalConfig.Entry entry : PortalConfig.get().extraPortalBlocks) {
            named.put(entry.block, new Rule(entry.dimension, entry.home));
        }
        return named;
    }

    /** @param asked whether someone asks for one portal: then nothing the settings leave out is left out */
    private static Map<Block, Rule> findRules(MinecraftServer server, boolean asked) {
        Map<Block, Rule> out = new IdentityHashMap<>();
        PortalConfig config = PortalConfig.get();
        if (!config.modPortals && !asked) {
            return out;
        }
        List<String> dimensions = new ArrayList<>();
        for (ResourceKey<Level> key : server.levelKeys()) {
            dimensions.add(Convert.dimensionId(key));
        }
        Map<String, Rule> named = named();
        if (!asked && !Platforms.get().isModLoaded("customnetherportals")
            && config.extraPortalBlocks.stream().noneMatch(e -> e.block.equals("minecraft:nether_portal"))) {
            // Fire in a frame lights ours already. That mod fills frames of any shape with the vanilla block, without fire.
            named.remove("minecraft:nether_portal");
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = blockId(block);
            if (!id.contains("portal") && !named.containsKey(id) || !asked && config.ignoredPortalBlocks.contains(id)) {
                continue;
            }
            Rule rule = named.get(id);
            if (rule == null && !id.startsWith("minecraft:") && !id.startsWith(Reforged.MOD_ID + ":") && isPortal(block)) {
                rule = linkedDimensions(block);
                String guess = rule != null ? null : DimensionGuess.of(id, dimensions);
                if (guess != null) {
                    rule = new Rule(guess, OVERWORLD);
                }
            }
            if (rule == null) {
                continue;
            }
            if (rule != STORED && !dimensions.contains(rule.dimension())) {
                Reforged.LOG.atLevel(asked ? org.slf4j.event.Level.DEBUG : org.slf4j.event.Level.INFO).log("{} leads to {}, which does not exist here; its portals stay as they are", id, rule.dimension());
                continue;
            }
            out.put(block, rule);
        }
        if (!out.isEmpty() && !asked && rules == null) {
            StringBuilder names = new StringBuilder();
            out.forEach((block, rule) -> names.append(names.length() == 0 ? "" : ", ").append(blockId(block)).append(" -> ")
                .append(rule == STORED ? "(stored in the portal)" : rule.dimension()));
            Reforged.LOG.info("Portals of other mods that become see-through: {}", names);
        }
        return out;
    }

    /** DivineRPG keeps both ends of a portal in two public fields of the block. */
    private static Rule linkedDimensions(Block block) {
        try {
            Object root = block.getClass().getField("rootDimension").get(block);
            Object chain = block.getClass().getField("chainDimension").get(block);
            if (root instanceof ResourceKey<?> a && chain instanceof ResourceKey<?> b) {
                return new Rule(Convert.keyId(a), Convert.keyId(b));
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
        return null;
    }

    private static boolean isPortal(Block block) {
        if (block instanceof NetherPortalBlock) {
            return true;
        }
        //? if >=1.21 {
        if (block instanceof Portal) {
            return true;
        }
        //?}
        try {
            return block.defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
