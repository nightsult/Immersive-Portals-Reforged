package net.night.ipreforged.bridge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.night.ipreforged.Reforged;

//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public final class Ids {

    private Ids() {
    }

    //? if >=1.21.11 {
    /*public static Identifier make(String path) {
        return Identifier.fromNamespaceAndPath(Reforged.MOD_ID, path);
    }

    public static Identifier parse(String id) {
        return Identifier.parse(id);
    }
    *///?} elif >=1.21 {
    public static ResourceLocation make(String path) {
        return ResourceLocation.fromNamespaceAndPath(Reforged.MOD_ID, path);
    }

    public static ResourceLocation parse(String id) {
        return ResourceLocation.parse(id);
    }
    //?} else {
    /*public static ResourceLocation make(String path) {
        return new ResourceLocation(Reforged.MOD_ID, path);
    }

    public static ResourceLocation parse(String id) {
        return new ResourceLocation(id);
    }
    *///?}

    public static boolean isId(Object value) {
        //? if >=1.21.11 {
        /*return value instanceof Identifier;
        *///?} else {
        return value instanceof ResourceLocation;
        //?}
    }

    public static ResourceKey<Level> dimension(String id) {
        return ResourceKey.create(Registries.DIMENSION, parse(id));
    }
}
