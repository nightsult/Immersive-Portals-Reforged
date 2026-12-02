package net.night.ipreforged.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.night.ipreforged.client.view.PortalRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.3 {
/^import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
^///?} else {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.DeltaTracker;
//?}
*///?}

@Mixin(GameRenderer.class)
public abstract class GameRendererViewHookMixin {

    //? if >=26.3 {
    /*@WrapOperation(method = "renderLevel()V", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private GpuBufferSlice ipreforged$noteLevelProjection(ProjectionMatrixBuffer buffer, Matrix4f projection,
                                                          Operation<GpuBufferSlice> original) {
        PortalRenderer.noteLevelProjection(projection);
        return original.call(buffer, projection);
    }

    @Inject(method = "renderLevel()V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"))
    private void ipreforged$drawPortalViews(CallbackInfo ci) {
        GameRenderer self = (GameRenderer) (Object) this;
        PortalRenderer.render(self.mainCamera(), Minecraft.getInstance().getDeltaTracker(),
            self.gameRenderState().levelRenderState.cameraRenderState);
    }
    *///?} elif >=1.21.2 {
    /*@WrapOperation(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    private GpuBufferSlice ipreforged$noteLevelProjection(ProjectionMatrixBuffer buffer, Matrix4f projection,
                                                          Operation<GpuBufferSlice> original) {
        PortalRenderer.noteLevelProjection(projection);
        return original.call(buffer, projection);
    }

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V"))
    private void ipreforged$drawPortalViews(DeltaTracker delta, CallbackInfo ci) {
        GameRenderer self = (GameRenderer) (Object) this;
        PortalRenderer.render(self.getMainCamera(), delta, self.getGameRenderState().levelRenderState.cameraRenderState);
    }
    *///?}
}
