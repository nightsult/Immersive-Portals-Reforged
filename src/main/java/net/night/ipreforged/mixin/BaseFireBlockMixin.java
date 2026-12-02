package net.night.ipreforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.portal.PortalShape;
import net.night.ipreforged.server.NetherPortalHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {

    @WrapOperation(method = "onPlace", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/portal/PortalShape;findEmptyPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
    private Optional<PortalShape> ipreforged$lightImmersivePortal(LevelAccessor level, BlockPos pos, Direction.Axis axis,
                                                                Operation<Optional<PortalShape>> original) {
        if (level instanceof ServerLevel server && NetherPortalHandler.ignite(server, pos)) {
            return Optional.empty();
        }
        return original.call(level, pos, axis);
    }
}
