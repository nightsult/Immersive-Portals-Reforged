package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mutable;

@Mixin(GameRenderer.class)
public interface LightmapAccess {

    @Accessor("lightmap")
    Lightmap ipreforged$lightmap();

    @Mutable
    @Accessor("lightmap")
    void ipreforged$setLightmap(Lightmap lightmap);

    @Accessor("lightmapRenderStateExtractor")
    LightmapRenderStateExtractor ipreforged$lightExtractor();
}
*///?} else {
import net.minecraft.client.renderer.LightTexture;

@Mixin(LightTexture.class)
public interface LightmapAccess {

    @Accessor("updateLightTexture")
    void ipreforged$setNeedsUpdate(boolean needsUpdate);
}
//?}
