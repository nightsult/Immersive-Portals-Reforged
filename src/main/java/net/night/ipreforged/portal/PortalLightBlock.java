package net.night.ipreforged.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PortalLightBlock extends Block {

    public static final int GLOW = 15;

    public PortalLightBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties gateProperties() {
        return BlockBehaviour.Properties.of()
            //? if >=26.1 {
            /*.noCollision()
            *///?} else {
            .noCollission()
            //?}
            .noOcclusion()
            .noLootTable()
            .replaceable()
            .instabreak()
            //? if >=26.3 {
            /*.pushReaction(PushReaction.POPPED)
            *///?} else {
            .pushReaction(PushReaction.DESTROY)
            //?}
            .sound(SoundType.GLASS)
            .lightLevel(state -> GLOW);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
