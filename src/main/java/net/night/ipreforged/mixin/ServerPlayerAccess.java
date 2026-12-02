package net.night.ipreforged.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerPlayer.class)
public interface ServerPlayerAccess {

    @Invoker("triggerDimensionChangeTriggers")
    void ipreforged$triggerDimensionChangeTriggers(ServerLevel origin);

    @Accessor("enteredNetherPosition")
    void ipreforged$setEnteredNetherPosition(Vec3 position);
}
