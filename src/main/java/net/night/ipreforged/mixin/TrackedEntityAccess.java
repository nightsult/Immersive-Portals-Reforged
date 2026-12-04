package net.night.ipreforged.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackedEntityAccess {

    @Accessor("entity")
    Entity ipreforged$entity();

    @Accessor("serverEntity")
    ServerEntity ipreforged$serverEntity();

    @Accessor("range")
    int ipreforged$range();

    @Accessor("seenBy")
    Set<ServerPlayerConnection> ipreforged$seenBy();
}
