package net.night.ipreforged.bridge;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=1.21.11 {
/*import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.resources.ResourceLocation;
//?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.function.Predicate;

//? if >=1.21.2 {
/*import net.minecraft.world.level.portal.TeleportTransition;
*///?} elif >=1.21 {
import net.minecraft.world.level.portal.DimensionTransition;
//?}

public final class Versioned {

    private Versioned() {
    }

    //? if >=1.21.11 {
    /*public static ArgumentType<Identifier> idArgument() {
        return IdentifierArgument.id();
    }

    public static String id(CommandContext<CommandSourceStack> ctx, String name) {
        return IdentifierArgument.getId(ctx, name).toString();
    }
    *///?} else {
    public static ArgumentType<ResourceLocation> idArgument() {
        return ResourceLocationArgument.id();
    }

    public static String id(CommandContext<CommandSourceStack> ctx, String name) {
        return ResourceLocationArgument.getId(ctx, name).toString();
    }
    //?}

    public static boolean blockExists(String id) {
        return !id.equals("minecraft:air") && BuiltInRegistries.BLOCK.containsKey(Ids.parse(id));
    }

    public static Predicate<CommandSourceStack> gamemasters() {
        //? if >=26.1 {
        /*return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
        *///?} else {
        return source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);
        //?}
    }

    public static Entity teleport(Entity entity, ServerLevel to, Vec3 pos, Vec3 velocity, float yaw, float pitch) {
        //? if >=1.21.2 {
        /*return entity.teleport(new TeleportTransition(to, pos, velocity, yaw, pitch, TeleportTransition.DO_NOTHING));
        *///?} elif >=1.21 {
        if (entity.level() == to) {
            entity.teleportTo(to, pos.x, pos.y, pos.z, Set.of(), yaw, pitch);
            entity.setDeltaMovement(velocity);
            entity.hurtMarked = true;
            return entity;
        }
        return entity.changeDimension(new DimensionTransition(to, pos, velocity, yaw, pitch, DimensionTransition.DO_NOTHING));
        //?} else {
        /*if (entity instanceof ServerPlayer player) {
            player.teleportTo(to, pos.x, pos.y, pos.z, yaw, pitch);
            player.setDeltaMovement(velocity);
            player.hurtMarked = true;
            return player;
        }
        boolean sameLevel = entity.level() == to;
        if (!entity.teleportTo(to, pos.x, pos.y, pos.z, Set.of(), yaw, pitch)) {
            return null;
        }
        if (sameLevel) {
            entity.setDeltaMovement(velocity);
            entity.hurtMarked = true;
            return entity;
        }
        return null;
        *///?}
    }

    public static boolean isSpectator(Entity entity) {
        return entity instanceof ServerPlayer player && player.isSpectator();
    }
}
