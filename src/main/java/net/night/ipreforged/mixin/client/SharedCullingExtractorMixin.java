package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.core.SectionPos;
import net.night.ipreforged.client.view.SharedCulling;
import org.spongepowered.asm.mixin.injection.At;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=26.3 {
/*@Mixin(LevelExtractor.class)
*///?} else {
@Mixin(Minecraft.class)
//?}
public abstract class SharedCullingExtractorMixin {

    //? if >=26.3 {
    /*@WrapOperation(method = "extract",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/SectionUpdateTracker;repositionCamera(Lnet/minecraft/core/SectionPos;)V"))
    private void ipreforged$keepTracker(SectionUpdateTracker tracker, SectionPos center, Operation<Void> original) {
        if (!SharedCulling.following()) {
            original.call(tracker, center);
        }
    }
    *///?}
}
