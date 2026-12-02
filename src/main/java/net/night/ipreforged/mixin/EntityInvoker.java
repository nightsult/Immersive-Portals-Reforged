package net.night.ipreforged.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityInvoker {

    @Invoker("setLevel")
    void ipreforged$setLevel(Level level);

    @Invoker("unsetRemoved")
    void ipreforged$unsetRemoved();
}
