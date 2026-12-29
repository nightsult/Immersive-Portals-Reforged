package net.night.ipreforged.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.ReforgedApi;
import net.night.ipreforged.api.event.PortalEvents;
import net.night.ipreforged.api.portal.PortalBuilder;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Versioned;
import net.night.ipreforged.core.portal.PortalSpec;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.portal.PortalGroups;
import net.night.ipreforged.server.ModPortals;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class IprCommand {

    private static final double SEARCH_RADIUS = 16.0;
    private static final int NEAR = 6;

    private IprCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ipr")
            .requires(Versioned.gamemasters())
            .then(Commands.literal("make")
                .then(Commands.argument("width", DoubleArgumentType.doubleArg(0.25, 64))
                    .then(Commands.argument("height", DoubleArgumentType.doubleArg(0.25, 64))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                            .then(Commands.argument("destination", Vec3Argument.vec3())
                                .executes(ctx -> make(ctx, true, true))
                                .then(Commands.argument("twoWay", BoolArgumentType.bool())
                                    .executes(ctx -> make(ctx, BoolArgumentType.getBool(ctx, "twoWay"), true))
                                    .then(Commands.argument("twoSided", BoolArgumentType.bool())
                                        .executes(ctx -> make(ctx, BoolArgumentType.getBool(ctx, "twoWay"),
                                            BoolArgumentType.getBool(ctx, "twoSided"))))))))))
            .then(Commands.literal("remove").executes(IprCommand::remove))
            .then(Commands.literal("info").executes(IprCommand::info))
            .then(Commands.literal("convert")
                .executes(ctx -> convert(ctx, null))
                .then(Commands.argument("dimension", DimensionArgument.dimension())
                    .executes(ctx -> convert(ctx, DimensionArgument.getDimension(ctx, "dimension")))))
            .then(Commands.literal("portals")
                .then(Commands.literal("list").executes(IprCommand::listPortals))
                .then(Commands.literal("add")
                    .then(Commands.argument("block", Versioned.idArgument())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ModPortals.candidates(), builder))
                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                            .executes(ctx -> addPortal(ctx, ctx.getSource().getServer().overworld()))
                            .then(Commands.argument("home", DimensionArgument.dimension())
                                .executes(ctx -> addPortal(ctx, DimensionArgument.getDimension(ctx, "home")))))))
                .then(Commands.literal("remove")
                    .then(Commands.argument("block", Versioned.idArgument())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                            ModPortals.known(ctx.getSource().getServer()).keySet(), builder))
                        .executes(IprCommand::removePortal)))));
    }

    /** The portal looked at, or else the nearest one, becomes see-through without lighting it again. */
    private static int convert(CommandContext<CommandSourceStack> ctx, ServerLevel target) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        BlockPos found = portalBlock(level, player);
        ModPortals.Outcome outcome = found == null ? ModPortals.Outcome.NO_PORTAL : ModPortals.convert(level, found, target);
        String key = "commands.ipreforged.convert." + outcome.name().toLowerCase(Locale.ROOT);
        if (outcome != ModPortals.Outcome.DONE) {
            ctx.getSource().sendFailure(Component.translatable(key));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable(key), true);
        return 1;
    }

    private static BlockPos portalBlock(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (double along = 0.0; along <= SEARCH_RADIUS; along += 0.125) {
            BlockPos pos = BlockPos.containing(eye.add(look.scale(along)));
            if (level.isLoaded(pos) && ModPortals.convertible(level.getBlockState(pos))) {
                return pos;
            }
        }
        BlockPos here = player.blockPosition();
        BlockPos nearest = null;
        for (BlockPos pos : BlockPos.betweenClosed(here.offset(-NEAR, -NEAR, -NEAR), here.offset(NEAR, NEAR, NEAR))) {
            if ((nearest == null || pos.distSqr(here) < nearest.distSqr(here)) && level.isLoaded(pos)
                && ModPortals.convertible(level.getBlockState(pos))) {
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    private static int addPortal(CommandContext<CommandSourceStack> ctx, ServerLevel home) throws CommandSyntaxException {
        String block = Versioned.id(ctx, "block");
        String dimension = Convert.dimensionId(DimensionArgument.getDimension(ctx, "dimension").dimension());
        String back = Convert.dimensionId(home.dimension());
        if (!Versioned.blockExists(block)) {
            ctx.getSource().sendFailure(Component.translatable("commands.ipreforged.portals.unknown_block", block));
            return 0;
        }
        if (dimension.equals(back)) {
            ctx.getSource().sendFailure(Component.translatable("commands.ipreforged.portals.same_dimension"));
            return 0;
        }
        return report(ctx, ModPortals.add(block, dimension, back),
            Component.translatable("commands.ipreforged.portals.added", block, dimension, back));
    }

    private static int removePortal(CommandContext<CommandSourceStack> ctx) {
        String block = Versioned.id(ctx, "block");
        return report(ctx, ModPortals.remove(block), Component.translatable("commands.ipreforged.portals.removed", block));
    }

    private static int report(CommandContext<CommandSourceStack> ctx, boolean saved, Component done) {
        ctx.getSource().sendSuccess(() -> done, true);
        if (!saved) {
            ctx.getSource().sendFailure(Component.translatable("commands.ipreforged.portals.not_saved"));
        }
        return 1;
    }

    private static int listPortals(CommandContext<CommandSourceStack> ctx) {
        Map<String, String> known = ModPortals.known(ctx.getSource().getServer());
        if (known.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.ipreforged.portals.none"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.ipreforged.portals.list", known.size()), false);
        known.forEach((block, dimension) -> ctx.getSource().sendSuccess(() -> Component.literal(" " + block + " → ").append(
            dimension == null ? Component.translatable("commands.ipreforged.portals.stored") : Component.literal(dimension)), false));
        return known.size();
    }

    private static int make(CommandContext<CommandSourceStack> ctx, boolean twoWay, boolean twoSided)
        throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        double width = DoubleArgumentType.getDouble(ctx, "width");
        double height = DoubleArgumentType.getDouble(ctx, "height");
        ServerLevel target = DimensionArgument.getDimension(ctx, "dimension");
        Vec3 destination = Vec3Argument.getVec3(ctx, "destination");

        Direction look = player.getDirection();
        Vec3 feet = player.position();
        Vec3 origin = new Vec3(
            Math.floor(feet.x) + 0.5 + look.getStepX() * 2.0,
            feet.y + height / 2.0,
            Math.floor(feet.z) + 0.5 + look.getStepZ() * 2.0);
        Vec3 exit = new Vec3(destination.x, destination.y + height / 2.0, destination.z);

        PortalBuilder builder = ReforgedApi.get().portals().builder((ServerLevel) player.level())
            .origin(origin)
            .facing(look.getOpposite())
            .size(width, height)
            .destination(target.dimension(), exit);
        if (twoWay) {
            builder.twoWay();
        }
        if (twoSided) {
            builder.twoSided();
        }
        try {
            UUID group = builder.build();
            ctx.getSource().sendSuccess(() -> Component.literal("Portal group " + group + " created"), true);
            return 1;
        } catch (RuntimeException e) {
            ctx.getSource().sendFailure(Component.literal("Could not create portal: " + e.getMessage()));
            return 0;
        }
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        PortalEntity nearest = nearest(ctx.getSource().getPlayerOrException());
        if (nearest == null || nearest.spec() == null) {
            ctx.getSource().sendFailure(Component.literal("No portal within " + (int) SEARCH_RADIUS + " blocks"));
            return 0;
        }
        int n = PortalGroups.remove(ctx.getSource().getServer(), nearest.spec().group(), PortalEvents.RemovalCause.COMMAND);
        ctx.getSource().sendSuccess(() -> Component.literal("Removed " + n + " portal surface(s)"), true);
        return n;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        PortalEntity nearest = nearest(ctx.getSource().getPlayerOrException());
        if (nearest == null || nearest.spec() == null) {
            ctx.getSource().sendFailure(Component.literal("No portal within " + (int) SEARCH_RADIUS + " blocks"));
            return 0;
        }
        PortalSpec s = nearest.spec();
        String text = String.format("Portal %s%n group %s (%s)%n at %s → %s %s%n scale %.4f, flags 0x%x, shape %s",
            nearest.getUUID(), s.group(), s.role(), s.origin(), s.targetDimension(), s.exitOrigin(),
            s.scale(), s.flags(), s.shape().kind());
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static PortalEntity nearest(ServerPlayer player) {
        List<PortalEntity> found = player.level().getEntitiesOfClass(PortalEntity.class,
            player.getBoundingBox().inflate(SEARCH_RADIUS));
        return found.stream()
            .min(Comparator.comparingDouble(p -> p.snapshot() == null
                ? Double.MAX_VALUE
                : p.snapshot().distanceTo(Convert.vec(player.getEyePosition()))))
            .orElse(null);
    }
}
