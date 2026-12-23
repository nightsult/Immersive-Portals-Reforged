package net.night.ipreforged.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.night.ipreforged.server.ModPortals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockPlacedMixin {

    @Inject(method = "onPlace", at = @At("HEAD"))
    private void ipreforged$portalPlaced(Level level, BlockPos pos, BlockState before, boolean moved, CallbackInfo ci) {
        if (level instanceof ServerLevel server) {
            ModPortals.onPlaced(server, pos, (BlockState) (Object) this, before);
        }
    }
}
