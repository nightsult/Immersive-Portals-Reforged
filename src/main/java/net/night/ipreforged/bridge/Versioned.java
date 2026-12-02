package net.night.ipreforged.bridge;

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
