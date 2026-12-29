package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.night.ipreforged.client.view.PortalRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.2 {
/*import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.3 {
/^import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
^///?} else {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.joml.Matrix4fc;
//?}
*///?} else {
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
//? if =1.21.1 {
import net.minecraft.client.DeltaTracker;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///?}
//?}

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

    @WrapOperation(method = "renderLevel()V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"))
    private void ipreforged$levelFromBehindPortal(LevelRenderer renderer, GraphicsResourceAllocator resources, boolean outline,
                                                  CameraRenderState camera, GpuBufferSlice fog, Vector4f fogColor, boolean sky,
                                                  boolean effects, Operation<Void> original) {
        PortalRenderer.drawLevel(((GameRenderer) (Object) this).mainCamera(), camera,
            () -> original.call(renderer, resources, outline, camera, fog, fogColor, sky, effects));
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

    @WrapOperation(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V"))
    private void ipreforged$levelFromBehindPortal(LevelRenderer renderer, GraphicsResourceAllocator resources, DeltaTracker delta,
                                                  boolean outline, CameraRenderState camera, Matrix4fc view, GpuBufferSlice fog,
                                                  Vector4f fogColor, boolean sky, ChunkSectionsToRender sections,
                                                  Operation<Void> original) {
        PortalRenderer.drawLevel(((GameRenderer) (Object) this).getMainCamera(), camera,
            () -> original.call(renderer, resources, delta, outline, camera, view, fog, fogColor, sky, sections));
    }

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V"))
    private void ipreforged$drawPortalViews(DeltaTracker delta, CallbackInfo ci) {
        GameRenderer self = (GameRenderer) (Object) this;
        PortalRenderer.render(self.getMainCamera(), delta, self.getGameRenderState().levelRenderState.cameraRenderState);
    }
    *///?} elif =1.21.1 {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void ipreforged$levelFromBehindPortal(LevelRenderer renderer, DeltaTracker delta, boolean outline, Camera camera,
                                                  GameRenderer self, LightTexture light, Matrix4f view, Matrix4f projection,
                                                  Operation<Void> original) {
        PortalRenderer.drawLevel(camera, view, projection,
            used -> original.call(renderer, delta, outline, camera, self, light, view, used));
    }
    //?} else {
    /*@WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"))
    private void ipreforged$levelFromBehindPortal(LevelRenderer renderer, PoseStack pose, float partialTick, long nanos,
                                                  boolean outline, Camera camera, GameRenderer self, LightTexture light,
                                                  Matrix4f projection, Operation<Void> original) {
        PortalRenderer.drawLevel(camera, new Matrix4f(pose.last().pose()), projection,
            used -> original.call(renderer, pose, partialTick, nanos, outline, camera, self, light, used));
    }
    *///?}
}
