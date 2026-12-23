package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if =1.20.1 {
/*import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderChunkRegion.class)
public interface RenderRegionAccess {

    @Accessor("level")
    Level ipreforged$level();
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface RenderRegionAccess {
}
//?}
