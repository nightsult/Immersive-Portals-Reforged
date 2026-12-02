package net.night.ipreforged.bridge;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.plan.LoadPlan;

public final class Convert {

    private Convert() {
    }

    public static Vec3D vec(Vec3 v) {
        return new Vec3D(v.x, v.y, v.z);
    }

    public static Vec3 vec(Vec3D v) {
        return new Vec3(v.x(), v.y(), v.z());
    }

    public static Box3D box(AABB b) {
        return new Box3D(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }

    public static AABB box(Box3D b) {
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
    }

    public static String dimensionId(ResourceKey<Level> key) {
        return keyId(key);
    }

    public static String keyId(ResourceKey<?> key) {
        //? if >=1.21.11 {
        /*return key.identifier().toString();
        *///?} else {
        return key.location().toString();
        //?}
    }

    public static long chunkKey(ChunkPos pos) {
        //? if >=1.21.2 {
        /*return pos.pack();
        *///?} else {
        return pos.toLong();
        //?}
    }

    public static long planKey(ChunkPos pos) {
        return LoadPlan.key(pos.getMinBlockX() >> 4, pos.getMinBlockZ() >> 4);
    }

    public static String dimensionTypeId(Level level) {
        return level.dimensionTypeRegistration().unwrapKey().map(Convert::keyId).orElse("minecraft:overworld");
    }
}
