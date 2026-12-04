package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21 {
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.night.ipreforged.client.view.SharedCulling;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}
//? if >=26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} elif >=1.21 {
import net.minecraft.client.Camera;
//?}

//? if >=1.21 {
@Mixin(SectionOcclusionGraph.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public abstract class SharedCullingGraphMixin {

    //? if >=26.3 {
    /*@ModifyExpressionValue(method = "update",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/CameraRenderState;isFrustumCaptured:Z"))
    private boolean ipreforged$keepGraph(boolean captured) {
        return captured || SharedCulling.following();
    }

    @ModifyVariable(method = "scheduleFullUpdate", at = @At("HEAD"), argsOnly = true)
    private CameraRenderState ipreforged$pinCamera(CameraRenderState camera) {
        return SharedCulling.pin(camera);
    }
    *///?} elif >=1.21 {
    @ModifyVariable(method = "scheduleFullUpdate", at = @At("HEAD"), argsOnly = true)
    private Camera ipreforged$pinCamera(Camera camera) {
        return SharedCulling.pin(camera);
    }
    //?}
}
