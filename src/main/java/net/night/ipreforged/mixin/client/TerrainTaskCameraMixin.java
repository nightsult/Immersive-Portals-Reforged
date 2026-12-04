package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.client.view.TerrainTaskCamera;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.atomic.AtomicReference;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=26.3 {
/*@Mixin(targets = {
    "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$CompileTask",
    "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$ResortTransparencyTask"
})
*///?} elif >=1.21.2 {
/*@Mixin(targets = {
    "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask",
    "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$ResortTransparencyTask"
})
*///?} else {
@Mixin(Minecraft.class)
//?}
public abstract class TerrainTaskCameraMixin {

    //? if >=1.21.2 {
    /*@ModifyExpressionValue(method = "doTask", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;cameraPosition:Ljava/util/concurrent/atomic/AtomicReference;"))
    private AtomicReference<Vec3> ipreforged$pinnedCamera(AtomicReference<Vec3> camera) {
        Vec3 pinned = ((TerrainTaskCamera) this).ipreforged$pinnedCamera();
        return pinned == null ? camera : new AtomicReference<>(pinned);
    }
    *///?}
}
