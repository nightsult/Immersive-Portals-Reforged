package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface ViewAreaAccess {
}
*///?} elif >=1.21.2 {
/*import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ViewArea.class)
public interface ViewAreaAccess {

    @Invoker("getRenderSection")
    SectionRenderDispatcher.RenderSection ipreforged$getRenderSection(long sectionNode);
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface ViewAreaAccess {
}
//?}
