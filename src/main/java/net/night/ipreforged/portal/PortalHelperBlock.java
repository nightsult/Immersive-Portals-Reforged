package net.night.ipreforged.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.night.ipreforged.server.PortalHelper;
//? if =1.21.1 {
import net.minecraft.world.ItemInteractionResult;
//?}

/** Frame block for portals to any dimension: an empty hand picks the destination, flint and steel opens the portal. */
public class PortalHelperBlock extends Block {

    public PortalHelperBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties helperProperties() {
        return BlockBehaviour.Properties.of()
            .strength(3.0F, 1200.0F)
            .requiresCorrectToolForDrops()
            .sound(SoundType.AMETHYST)
            .lightLevel(state -> 5);
    }

    private static boolean lights(ItemStack stack) {
        return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
    }

    private static void light(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer owner) {
            PortalHelper.light(server, owner, stack, hand, pos, hit.getDirection());
        }
    }

    private static void choose(Level level, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer owner) {
            PortalHelper.choose(server, owner);
        }
    }

    //? if =1.20.1 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (lights(stack)) {
            light(stack, level, pos, player, hand, hit);
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            choose(level, player);
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }
    *///?}

    //? if =1.21.1 {
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (lights(stack)) {
            light(stack, level, pos, player, hand, hit);
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
            : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
    //?}

    //? if >=1.21.2 {
    /*@Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (lights(stack)) {
            light(stack, level, pos, player, hand, hit);
            return InteractionResult.SUCCESS;
        }
        return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
    }
    *///?}

    //? if >=1.21 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        choose(level, player);
        return InteractionResult.SUCCESS;
    }
    //?}
}
