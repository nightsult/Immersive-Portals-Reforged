package net.night.ipreforged.server;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.PortalSpec;
//? if <1.21.2 {
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.platform.Platforms;

import java.util.List;
import java.util.Set;
//?}

/**
 * Infinite Dimensions makes its portals out of vanilla Nether portals: a book thrown into one picks the dimension. Lit
 * frames hold no such blocks here, so when a book goes through one, the opening is filled with them and the book is
 * handed over. What the other mod makes of it is then taken over like any mod's portal, see {@link ModPortals}.
 */
final class BookPortals {

    private BookPortals() {
    }

    //? if <1.21.2 {
    private static final Set<String> BOOKS = Set.of("minecraft:writable_book", "minecraft:written_book",
        "computercraft:printed_page", "computercraft:printed_pages", "computercraft:printed_book");

    /** Returns whether the item was used up or the portal replaced, so that nothing is left to teleport. */
    static boolean thrown(ServerLevel level, PortalSpec spec, PortalSnapshot portal, Entity entity) {
        if (!(entity instanceof ItemEntity item) || !portal.hasFlag(PortalFlags.FRAME_BOUND)
            || portal.hasFlag(PortalFlags.ANY_FRAME) || !Platforms.get().isModLoaded("infinity")) {
            return false;
        }
        String id = BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString();
        List<BlockPos> cells = NetherPortalHandler.openingCells(portal);
        if (cells.isEmpty() || !BOOKS.contains(id) && !id.startsWith("infinity:")) {
            return false;
        }
        NetherPortalHandler.breakGate(level, spec.group());
        Direction.Axis axis = Math.abs(portal.frame().normal().x()) > 0.5 ? Direction.Axis.Z : Direction.Axis.X;
        BlockState purple = Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, axis);
        for (BlockPos cell : cells) {
            level.setBlock(cell, purple, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        BlockPos first = cells.get(0);
        purple.entityInside(level, first, item);
        if (!level.getBlockState(first).is(Blocks.NETHER_PORTAL)) {
            Reforged.LOG.info("A {} thrown into the portal at {} was handed to Infinite Dimensions", id, first);
            return true;
        }
        for (BlockPos cell : cells) {
            level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        NetherPortalHandler.ignite(level, first);
        return item.isRemoved();
    }
    //?} else {
    /*static boolean thrown(ServerLevel level, PortalSpec spec, PortalSnapshot portal, Entity entity) {
        return false;
    }
    *///?}
}
