package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21 {
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.night.ipreforged.client.view.SharedCulling;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}
//? if =1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Unique;
//?}

//? if >=1.21 {
@Mixin(LevelRenderer.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public abstract class SharedCullingMixin {

    //? if >=26.3 {
    /*@Inject(method = "repositionCamera", at = @At("HEAD"), cancellable = true)
    private void ipreforged$keepSectionGrid(CallbackInfo ci) {
        if (SharedCulling.following()) {
            ci.cancel();
        }
    }

    @Inject(method = "scheduleTranslucentSectionResort", at = @At("HEAD"), cancellable = true)
    private void ipreforged$keepSortPoint(CallbackInfo ci) {
        if (SharedCulling.following()) {
            ci.cancel();
        }
    }
    *///?} elif >=1.21.2 {
    /*@Shadow
    private void applyFrustum(Frustum frustum) {
        throw new AssertionError();
    }

    @Inject(method = "cullTerrain", at = @At("HEAD"), cancellable = true)
    private void ipreforged$cullFollower(Camera camera, Frustum frustum, boolean spectator, CallbackInfo ci) {
        if (SharedCulling.following()) {
            applyFrustum(LevelRenderer.offsetFrustum(frustum));
            ci.cancel();
        }
    }

    @Inject(method = "scheduleTranslucentSectionResort", at = @At("HEAD"), cancellable = true)
    private void ipreforged$keepSortPoint(CallbackInfo ci) {
        if (SharedCulling.following()) {
            ci.cancel();
        }
    }
    *///?} elif >=1.21 {
    @Shadow
    private double xTransparentOld;
    @Shadow
    private double yTransparentOld;
    @Shadow
    private double zTransparentOld;
    @Unique
    private boolean ipreforged$sortPointKept;
    @Unique
    private double ipreforged$sortX;
    @Unique
    private double ipreforged$sortY;
    @Unique
    private double ipreforged$sortZ;

    @Shadow
    private void applyFrustum(Frustum frustum) {
        throw new AssertionError();
    }

    @Inject(method = "setupRender", at = @At("HEAD"), cancellable = true)
    private void ipreforged$cullFollower(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo ci) {
        if (SharedCulling.following()) {
            applyFrustum(LevelRenderer.offsetFrustum(frustum));
            ci.cancel();
        }
    }

    @WrapOperation(method = "setupRender",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;consumeFrustumUpdate()Z"))
    private boolean ipreforged$refrustum(SectionOcclusionGraph graph, Operation<Boolean> original) {
        return original.call(graph) || SharedCulling.refrustum();
    }

    @Inject(method = "renderSectionLayer", at = @At("HEAD"))
    private void ipreforged$keepSortPoint(RenderType type, double x, double y, double z, Matrix4f view, Matrix4f projection,
                                          CallbackInfo ci) {
        if (SharedCulling.following() && type == RenderType.translucent()) {
            ipreforged$sortPointKept = true;
            ipreforged$sortX = xTransparentOld;
            ipreforged$sortY = yTransparentOld;
            ipreforged$sortZ = zTransparentOld;
            xTransparentOld = x;
            yTransparentOld = y;
            zTransparentOld = z;
        }
    }

    @Inject(method = "renderSectionLayer", at = @At("RETURN"))
    private void ipreforged$restoreSortPoint(CallbackInfo ci) {
        if (ipreforged$sortPointKept) {
            ipreforged$sortPointKept = false;
            xTransparentOld = ipreforged$sortX;
            yTransparentOld = ipreforged$sortY;
            zTransparentOld = ipreforged$sortZ;
        }
    }
    //?}
}
