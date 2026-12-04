package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicBoolean;

@Mixin(SectionOcclusionGraph.class)
public interface SectionOcclusionGraphAccess {

    @Accessor("needsFrustumUpdate")
    AtomicBoolean ipreforged$needsFrustumUpdate();
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface SectionOcclusionGraphAccess {
}
//?}
