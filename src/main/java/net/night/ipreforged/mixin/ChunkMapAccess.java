package net.night.ipreforged.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapAccess {

    @Accessor("entityMap")
    Int2ObjectMap<?> ipreforged$entityMap();

    @Accessor("level")
    ServerLevel ipreforged$level();
}
