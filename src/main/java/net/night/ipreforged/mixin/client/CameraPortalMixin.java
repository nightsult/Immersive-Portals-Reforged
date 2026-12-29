package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.BlockHitResult;
import net.night.ipreforged.client.view.CameraPortal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.2 {
/*import net.minecraft.world.level.Level;
*///?} else {
import net.minecraft.world.level.BlockGetter;
//?}

@Mixin(Camera.class)
public abstract class CameraPortalMixin {

    //? if >=1.21.2 {
    /*@WrapOperation(method = "getMaxZoom", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult ipreforged$zoomThroughPortal(Level level, ClipContext ray, Operation<BlockHitResult> original) {
    *///?} else {
    @WrapOperation(method = "getMaxZoom", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/BlockGetter;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult ipreforged$zoomThroughPortal(BlockGetter level, ClipContext ray, Operation<BlockHitResult> original) {
    //?}
        return CameraPortal.clip((Camera) (Object) this, ray, own -> original.call(level, own));
    }

    /** Behind a portal the camera is not in what the player's level has at that place. */
    @Inject(method = "getFluidInCamera", at = @At("HEAD"), cancellable = true)
    private void ipreforged$noFluidBehindPortal(CallbackInfoReturnable<FogType> cir) {
        if (CameraPortal.between((Camera) (Object) this) != null) {
            cir.setReturnValue(FogType.NONE);
        }
    }
}
