package net.night.ipreforged.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererCameraAccess {

    @Mutable
    @Accessor("mainCamera")
    void ipreforged$setMainCamera(Camera camera);
}
