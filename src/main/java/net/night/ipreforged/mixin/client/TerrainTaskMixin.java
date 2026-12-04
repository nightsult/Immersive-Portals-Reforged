package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.client.view.TerrainGrids;
import net.night.ipreforged.client.view.TerrainTaskCamera;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if >=26.3 {
/*@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$SectionTask")
*///?} elif >=1.21.2 {
/*@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$CompileTask")
*///?} else {
@Mixin(Minecraft.class)
//?}
//? if >=1.21.2 {
/*public abstract class TerrainTaskMixin implements TerrainTaskCamera {

    @Unique
    private Vec3 ipreforged$camera;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ipreforged$pinCamera(CallbackInfo ci) {
        ipreforged$camera = TerrainGrids.taskCamera();
    }

    @Override
    public Vec3 ipreforged$pinnedCamera() {
        return ipreforged$camera;
    }
}
*///?} else {
public abstract class TerrainTaskMixin {
}
//?}
