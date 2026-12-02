package net.night.ipreforged.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.night.ipreforged.client.ClientPortalCrossing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21 {
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
//?}

@Mixin(GameRenderer.class)
public abstract class FrameCrossingMixin {

    //? if >=26.3 {
    /*@Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void ipreforged$crossBeforeFrame(DeltaTracker delta, CallbackInfo ci) {
        ClientPortalCrossing.beforeFrame(ipreforged$cameraPartialTick(delta));
    }
    *///?} elif >=1.21.2 {
    /*@Inject(method = "update(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void ipreforged$crossBeforeFrame(DeltaTracker delta, boolean advance, CallbackInfo ci) {
        ClientPortalCrossing.beforeFrame(ipreforged$cameraPartialTick(delta));
    }
    *///?} elif =1.21.1 {
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void ipreforged$crossBeforeFrame(DeltaTracker delta, boolean renderLevel, CallbackInfo ci) {
        ClientPortalCrossing.beforeFrame(ipreforged$cameraPartialTick(delta));
    }
    //?} else {
    /*@Inject(method = "render(FJZ)V", at = @At("HEAD"))
    private void ipreforged$crossBeforeFrame(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        ClientPortalCrossing.beforeFrame(partialTick);
    }
    *///?}

    //? if >=1.21 {
    private static float ipreforged$cameraPartialTick(DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && mc.level.tickRateManager().isEntityFrozen(mc.player)) {
            return 1.0F;
        }
        return delta.getGameTimeDeltaPartialTick(true);
    }
    //?}

    @WrapOperation(method = "bobView", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void ipreforged$fadeBobNearPortals(PoseStack stack, float x, float y, float z, Operation<Void> original) {
        float scale = ClientPortalCrossing.bobScale();
        original.call(stack, x * scale, y * scale, z * scale);
    }
}
