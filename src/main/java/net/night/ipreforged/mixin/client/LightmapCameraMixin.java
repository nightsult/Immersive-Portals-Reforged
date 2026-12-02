package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.night.ipreforged.client.view.PortalRenderer;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapCameraMixin {

    //? if >=26.3 {
    /^@WrapOperation(method = "extract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/GameRenderer;mainCamera()Lnet/minecraft/client/Camera;"))
    ^///?} else {
    @WrapOperation(method = "extract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/GameRenderer;getMainCamera()Lnet/minecraft/client/Camera;"))
    //?}
    private Camera ipreforged$viewCamera(GameRenderer renderer, Operation<Camera> original) {
        Camera view = PortalRenderer.lightingCamera();
        return view != null ? view : original.call(renderer);
    }
}
*///?} else {
import net.minecraft.client.renderer.LightTexture;

@Mixin(LightTexture.class)
public abstract class LightmapCameraMixin {
}
//?}
