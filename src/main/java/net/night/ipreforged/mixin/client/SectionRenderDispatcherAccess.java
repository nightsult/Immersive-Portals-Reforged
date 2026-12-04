package net.night.ipreforged.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
/*import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicReference;
//? if >=26.3 {
/^import org.spongepowered.asm.mixin.Mutable;

import java.util.function.Consumer;
^///?}

@Mixin(SectionRenderDispatcher.class)
public interface SectionRenderDispatcherAccess {

    @Accessor("cameraPosition")
    AtomicReference<Vec3> ipreforged$cameraPosition();

    //? if >=26.3 {
    /^@Accessor("onSectionMeshUpdate")
    Consumer<SectionRenderDispatcher.RenderSection> ipreforged$onSectionMeshUpdate();

    @Mutable
    @Accessor("onSectionMeshUpdate")
    void ipreforged$setOnSectionMeshUpdate(Consumer<SectionRenderDispatcher.RenderSection> consumer);
    ^///?}
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public interface SectionRenderDispatcherAccess {
}
//?}
