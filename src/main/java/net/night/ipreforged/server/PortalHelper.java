package net.night.ipreforged.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.frame.BlockKind;
import net.night.ipreforged.core.frame.BlockLookup;
import net.night.ipreforged.core.frame.FrameScan;
import net.night.ipreforged.core.frame.FrameScanner;
import net.night.ipreforged.core.frame.PlaneAxis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
//? if =1.21.1 {
import net.minecraft.world.entity.LivingEntity;
//?}

/** What the Portal Helper block does on the server. */
public final class PortalHelper {

    private static final List<PlaneAxis> AXES = List.of(PlaneAxis.Z, PlaneAxis.X, PlaneAxis.Y);
    private static final Map<UUID, String> CHOSEN = new HashMap<>();

    private PortalHelper() {
    }

    public static void choose(ServerLevel level, ServerPlayer player) {
        if (!PortalConfig.get().portalHelper) {
            say(player, Component.translatable("message.ipreforged.helper.disabled"));
            return;
        }
        List<String> options = destinations(level);
        if (options.isEmpty()) {
            say(player, Component.translatable("message.ipreforged.helper.nowhere"));
            return;
        }
        int at = options.indexOf(CHOSEN.get(player.getUUID()));
        int next = Math.floorMod(at + (player.isShiftKeyDown() && at >= 0 ? -1 : 1), options.size());
        String chosen = options.get(next);
        CHOSEN.put(player.getUUID(), chosen);
        say(player, Component.translatable("message.ipreforged.helper.chosen", name(chosen), next + 1, options.size()));
    }

    public static void light(ServerLevel level, ServerPlayer player, ItemStack stack, InteractionHand hand, BlockPos block,
                             Direction face) {
        if (!PortalConfig.get().portalHelper) {
            say(player, Component.translatable("message.ipreforged.helper.disabled"));
            return;
        }
        List<String> options = destinations(level);
        String chosen = CHOSEN.get(player.getUUID());
        if (!options.contains(chosen)) {
            say(player, Component.translatable("message.ipreforged.helper.choose_first"));
            return;
        }
        FrameScan scan = findFrame(level, block, face);
        if (scan == null) {
            say(player, Component.translatable("message.ipreforged.helper.no_frame"));
            return;
        }
        if (NetherPortalHandler.holdsPortal(level, scan)) {
            say(player, Component.translatable("message.ipreforged.helper.already_open"));
            return;
        }
        ServerLevel target = level.getServer().getLevel(Ids.dimension(chosen));
        if (target == null || GateOpener.open(level, target, scan, ReforgedContent.portalHelper().defaultBlockState(),
            ModPortals.FLAGS) == null) {
            say(player, Component.translatable("message.ipreforged.helper.failed"));
            return;
        }
        level.playSound(null, block, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            wear(stack, player, hand);
        }
        say(player, Component.translatable("message.ipreforged.helper.opened", name(chosen)));
    }

    public static void reset() {
        CHOSEN.clear();
    }

    private static List<String> destinations(ServerLevel from) {
        List<String> out = new ArrayList<>();
        for (ServerLevel level : from.getServer().getAllLevels()) {
            String id = Convert.dimensionId(level.dimension());
            if (level != from && !PortalConfig.get().helperBlockedDimensions.contains(id)) {
                out.add(id);
            }
        }
        out.sort(Comparator.comparing((String id) -> !id.startsWith("minecraft:")).thenComparing(Comparator.naturalOrder()));
        return out;
    }

    private static FrameScan findFrame(ServerLevel level, BlockPos block, Direction face) {
        Block helper = ReforgedContent.portalHelper();
        Block light = ReforgedContent.portalLight();
        BlockLookup lookup = (x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (state.is(helper)) {
                return BlockKind.FRAME;
            }
            return state.isAir() || state.is(BlockTags.FIRE) || state.is(light) ? BlockKind.OPEN : BlockKind.SOLID;
        };
        List<BlockPos> starts = new ArrayList<>();
        starts.add(block.relative(face));
        for (Direction side : Direction.values()) {
            starts.add(block.relative(side));
        }
        for (BlockPos start : starts) {
            Optional<FrameScan> found = FrameScanner.scanAny(lookup, start.getX(), start.getY(), start.getZ(), AXES,
                NetherPortalHandler.LIMITS);
            if (found.isPresent()) {
                return found.get();
            }
        }
        return null;
    }

    private static void wear(ItemStack stack, ServerPlayer player, InteractionHand hand) {
        if (!stack.isDamageableItem()) {
            stack.shrink(1);
            return;
        }
        //? if >=1.21.2 {
        /*stack.hurtAndBreak(1, player, hand);
        *///?} elif =1.21.1 {
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        //?} else {
        /*stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        *///?}
    }

    private static Component name(String dimension) {
        String path = dimension.substring(dimension.indexOf(':') + 1);
        StringBuilder readable = new StringBuilder();
        for (String word : path.split("[_/]")) {
            if (!word.isEmpty()) {
                readable.append(readable.length() == 0 ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT))
                    .append(word.substring(1));
            }
        }
        return Component.translatableWithFallback("dimension." + dimension.replace(':', '.').replace('/', '.'),
            readable.toString());
    }

    private static void say(ServerPlayer player, Component text) {
        //? if >=26.1 {
        /*player.sendOverlayMessage(text);
        *///?} else {
        player.displayClientMessage(text, true);
        //?}
    }
}
