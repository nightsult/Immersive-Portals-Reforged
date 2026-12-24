package net.night.ipreforged.client.view;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.BlockHitResult;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.client.LevelScope;
import net.night.ipreforged.client.ModPayloads;
import net.night.ipreforged.client.dev.FrameRecorder;
import net.night.ipreforged.client.dev.CrossingStats;
import net.night.ipreforged.compat.FarsightCompat;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.core.math.LookAngles;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.math.Warp;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.Traversal;
import net.night.ipreforged.mixin.EntityInvoker;
import net.night.ipreforged.mixin.client.ClientPacketListenerAccessor;
import net.night.ipreforged.mixin.client.LightmapAccess;
import net.night.ipreforged.mixin.client.MinecraftAccessor;
import net.night.ipreforged.net.RemoteLevelPayload;
import net.night.ipreforged.net.RemotePacketPayload;
import net.night.ipreforged.net.TravelPayload;
import net.night.ipreforged.portal.PortalEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
//? if >=1.21 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?} else {
/*import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
*///?}
//? if >=1.21.2 {
/*import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.night.ipreforged.mixin.client.GameRendererFogAccess;
import net.night.ipreforged.mixin.client.LevelRendererStateAccessor;

import java.util.ArrayList;
import java.util.List;
*///?} else {
import net.night.ipreforged.mixin.client.AbstractClientPlayerAccessor;
//?}
//? if >=26.3 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
import net.night.ipreforged.mixin.client.LevelExtractorAccess;
*///?}

public final class RemoteLevelManager {

    public record RemoteWorld(String dimension, ResourceKey<Level> key, ClientLevel level, LevelRenderer renderer,
                              RenderBuffers buffers, Kit kit) {

        public LevelScope scope() {
            //? if >=26.3 {
            /*return LevelScope.enter(level, renderer, kit.extractor);
            *///?} else {
            return LevelScope.enter(level, renderer);
            //?}
        }
    }

    public static final class Kit {
        private static final int TAKEOVER_FRAMES = 20;

        UUID culledFor;
        UUID leader;
        private int overtaken;

        void elect(UUID first, boolean leaderDrawn) {
            if (first.equals(leader)) {
                overtaken = 0;
            } else if (!leaderDrawn || ++overtaken > TAKEOVER_FRAMES) {
                leader = first;
                overtaken = 0;
            }
        }

        //? if >=1.21.2 {
        /*final Lightmap lightmap = new Lightmap();
        final LightmapRenderStateExtractor lightExtractor =
            new LightmapRenderStateExtractor(Minecraft.getInstance().gameRenderer, Minecraft.getInstance());
        final LightmapRenderState lightState = new LightmapRenderState();
        private final List<ViewSlot> slots = new ArrayList<>();
        //? if >=26.3 {
        /^LevelExtractor extractor;
        ^///?}

        ViewSlot slot(int index) {
            while (slots.size() <= index) {
                slots.add(new ViewSlot());
            }
            return slots.get(index);
        }

        void tick() {
            lightExtractor.tick();
        }
        *///?} else {
        void tick() {
        }
        //?}
    }

    //? if >=1.21.2 {
    /*static final class ViewSlot {
        final ViewCamera camera = new ViewCamera();
        final FogRenderer fog = new FogRenderer();
    }
    *///?}

    private record ParkedRenderer(LevelRenderer renderer, RenderBuffers buffers, Kit kit) {
    }

    private static final int SECTION_BUILDERS = 2;

    private static final Deque<ParkedRenderer> PARKED = new ArrayDeque<>();
    private static final Map<String, RemoteWorld> WORLDS = new HashMap<>();
    private static ClientLevel mainLevel;
    private static boolean creatingRenderer;
    private static RenderBuffers mainBuffers;

    private RemoteLevelManager() {
    }

    public static RemoteWorld get(String dimension) {
        return WORLDS.get(dimension);
    }

    /** The client's level for a dimension: the player's own or one seen through a portal, or null. */
    public static ClientLevel level(String dimension) {
        return levelOf(Minecraft.getInstance(), dimension);
    }

    public static int count() {
        return WORLDS.size();
    }

    public static boolean creatingRenderer() {
        return creatingRenderer;
    }

    public static void resizeRenderers(int width, int height) {
        //? if >=1.21.2 {
        /*for (RemoteWorld world : WORLDS.values()) {
            world.renderer().resize(width, height);
        }
        for (ParkedRenderer parked : PARKED) {
            parked.renderer().resize(width, height);
        }
        *///?}
    }

    public static void onRemoteLevel(RemoteLevelPayload p) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (mc.level == null || connection == null) {
            return;
        }
        if (mainLevel == null) {
            mainLevel = mc.level;
        }
        ClientLevel own = ((ClientPacketListenerAccessor) connection).ipreforged$getLevel();
        if ((own != null && p.dimension().equals(Convert.dimensionId(own.dimension())))
            || p.dimension().equals(Convert.dimensionId(mc.level.dimension()))) {
            return;
        }
        RemoteWorld world = WORLDS.get(p.dimension());
        if (world == null) {
            try {
                world = create(mc, connection, p);
            } catch (RuntimeException e) {
                Reforged.LOG.error("Could not create client level for {}", p.dimension(), e);
                Reforged.PROFILER.reportError("client_levels", e);
                return;
            }
            WORLDS.put(p.dimension(), world);
            Reforged.LOG.info("Created remote client level {} (centre {},{} radius {})",
                p.dimension(), p.centerX(), p.centerZ(), p.radius());
        }
        world.level().getChunkSource().updateViewCenter(p.centerX(), p.centerZ());
        world.level().getChunkSource().updateViewRadius(p.radius());
    }

    public static void onRemotePacket(RemotePacketPayload p) {
        RemoteWorld world = WORLDS.get(p.dimension());
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return;
        }
        boolean own;
        if (world != null) {
            own = false;
        } else if (!UNCONFIRMED.isEmpty() && mc.level != null && p.dimension().equals(Convert.dimensionId(mc.level.dimension()))) {
            own = true;
        } else {
            return;
        }
        if (p.packet() instanceof ClientboundLevelChunkWithLightPacket) {
            CrossingStats.remotePacket();
        }
        boolean direct = p.packet() instanceof ClientboundForgetLevelChunkPacket && FarsightCompat.unloadDirectly(true);
        try (LevelScope scope = own ? LevelScope.enterMain(mc) : world.scope()) {
            if (p.packet() instanceof ClientboundBundlePacket bundle) {
                for (Packet<? super ClientGamePacketListener> part : bundle.subPackets()) {
                    apply(mc, part);
                }
            } else {
                apply(mc, p.packet());
            }
        } catch (RuntimeException e) {
            Reforged.LOG.warn("Failed to apply remote packet for {}: {}", p.dimension(), e.toString());
        } finally {
            if (direct) {
                FarsightCompat.unloadDirectly(false);
            }
        }
    }

    private static void apply(Minecraft mc, Packet<? super ClientGamePacketListener> packet) {
        if ((Object) packet instanceof ClientboundCustomPayloadPacket) {
            ModPayloads.handle(mc, () -> packet.handle(mc.getConnection()));
        } else {
            packet.handle(mc.getConnection());
        }
    }

    private static final Deque<String> UNCONFIRMED = new ArrayDeque<>();

    public static boolean crossLocally(PortalSnapshot portal) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        LocalPlayer player = mc.player;
        ClientLevel from = mc.level;
        RemoteWorld target = WORLDS.get(portal.targetDimension());
        if (connection == null || player == null || from == null || target == null) {
            return false;
        }
        long started = System.nanoTime();
        String fromDimension = Convert.dimensionId(from.dimension());
        WORLDS.remove(portal.targetDimension());
        switchLevels(mc, connection, player, from, target, () -> carryPlayer(player, portal), false);
        UNCONFIRMED.addLast(portal.targetDimension());
        Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG)
            .log("Crossed on the client: {} -> {} ({} chunks ready); the server follows", fromDimension,
                portal.targetDimension(), target.level().getChunkSource().getLoadedChunksCount());
        CrossingStats.travelled(System.nanoTime() - started);
        FrameRecorder.switched(fromDimension, portal.targetDimension());
        return true;
    }

    public static void onTravel(TravelPayload p) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        LocalPlayer player = mc.player;
        ClientLevel from = mc.level;
        if (connection == null || player == null || from == null) {
            return;
        }
        ClientPacketListenerAccessor listener = (ClientPacketListenerAccessor) connection;
        if (!UNCONFIRMED.isEmpty()) {
            if (UNCONFIRMED.peekFirst().equals(p.dimension())) {
                UNCONFIRMED.removeFirst();
                ClientLevel crossedInto = levelOf(mc, p.dimension());
                if (crossedInto == null) {
                    crossedInto = from;
                }
                listener.ipreforged$setLevel(crossedInto);
                listener.ipreforged$setLevelData(crossedInto.getLevelData());
                confirm(connection, p);
                return;
            }
            UNCONFIRMED.clear();
        }
        String fromDimension = Convert.dimensionId(from.dimension());
        if (fromDimension.equals(p.dimension())) {
            listener.ipreforged$setLevel(from);
            listener.ipreforged$setLevelData(from.getLevelData());
            if (p.portal().equals(TravelPayload.NO_PORTAL)) {
                placeAt(player, p);
            }
            confirm(connection, p);
            return;
        }
        long started = System.nanoTime();
        RemoteWorld target = WORLDS.remove(p.dimension());
        if (target == null) {
            try {
                target = create(mc, connection, new RemoteLevelPayload(p.dimension(), p.dimensionType(), p.flat(),
                    SectionPos.blockToSectionCoord(p.x()), SectionPos.blockToSectionCoord(p.z()),
                    listener.ipreforged$getServerChunkRadius(), p.seaLevel()));
            } catch (RuntimeException e) {
                Reforged.LOG.error("Could not create client level for {}", p.dimension(), e);
                Reforged.PROFILER.reportError("client_levels", e);
                return;
            }
        }
        PortalSnapshot portal = findPortal(from, p.portal(), player);
        switchLevels(mc, connection, player, from, target,
            portal != null ? () -> carryPlayer(player, portal) : () -> placeAt(player, p), true);
        Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG)
            .log("Seamless travel on the client: {} -> {} ({} chunks ready)", fromDimension, p.dimension(),
                mc.level.getChunkSource().getLoadedChunksCount());
        confirm(connection, p);
        CrossingStats.travelled(System.nanoTime() - started);
    }

    private static void switchLevels(Minecraft mc, ClientPacketListener connection, LocalPlayer player, ClientLevel from,
                                     RemoteWorld target, Runnable place, boolean listenerFollows) {
        ClientPacketListenerAccessor listener = (ClientPacketListenerAccessor) connection;
        String fromDimension = Convert.dimensionId(from.dimension());
        ClientLevel to = target.level();
        LevelRenderer fromRenderer = mc.levelRenderer;
        //? if >=1.21.2 {
        /*TerrainGrids.release(target.renderer());
        TerrainGrids.release(fromRenderer);
        *///?}
        //? if >=26.3 {
        /*RenderBuffers fromBuffers = mainBuffers != null ? mainBuffers : mc.gameRenderer.renderBuffers();
        *///?} else {
        RenderBuffers fromBuffers = mainBuffers != null ? mainBuffers : mc.renderBuffers();
        //?}

        from.removeEntity(player.getId(), Entity.RemovalReason.CHANGED_DIMENSION);
        ((EntityInvoker) player).ipreforged$setLevel(to);
        //? if <1.21.2 {
        ((AbstractClientPlayerAccessor) player).ipreforged$setClientLevel(to);
        //?}
        ((EntityInvoker) player).ipreforged$unsetRemoved();
        place.run();
        //? if >=1.21 {
        to.addEntity(player);
        //?} else {
        /*to.addPlayer(player.getId(), player);
        *///?}

        //? if >=1.21.2 {
        /*LevelRendererStateAccessor fromState = (LevelRendererStateAccessor) fromRenderer;
        LevelRendererStateAccessor toState = (LevelRendererStateAccessor) target.renderer();
        LevelRenderState mainState = fromState.ipreforged$levelRenderState();
        LevelRenderState otherState = toState.ipreforged$levelRenderState();
        fromState.ipreforged$setLevelRenderState(otherState);
        toState.ipreforged$setLevelRenderState(mainState);
        *///?}
        //? if >=26.3 {
        /*LevelExtractor fromExtractor = mc.levelExtractor;
        LevelExtractor toExtractor = target.kit().extractor;
        ((LevelExtractorAccess) fromExtractor).ipreforged$setLevelRenderState(otherState);
        ((LevelExtractorAccess) toExtractor).ipreforged$setLevelRenderState(mainState);
        *///?}

        mc.level = to;
        ((MinecraftAccessor) mc).ipreforged$setLevelRenderer(target.renderer());
        //? if <26.3 {
        if (RendererCompat.sharedTerrainRenderer()) {
            mc.levelRenderer.setLevel(to);
            RendererCompat.markChunksReady(to, SectionPos.blockToSectionCoord(player.getX()),
                SectionPos.blockToSectionCoord(player.getZ()), listener.ipreforged$getServerChunkRadius() + 1);
        }
        //?}
        //? if >=26.3 {
        /*((MinecraftAccessor) mc).ipreforged$setLevelExtractor(toExtractor);
        target.kit().extractor = fromExtractor;
        fromExtractor.onResourceManagerReload(mc.getResourceManager());
        toExtractor.onResourceManagerReload(mc.getResourceManager());
        *///?}
        mainBuffers = target.buffers();
        if (listenerFollows) {
            listener.ipreforged$setLevel(to);
            listener.ipreforged$setLevelData(to.getLevelData());
        }
        mc.particleEngine.setLevel(to);
        //? if >=1.21.2 {
        /*mc.gameRenderer.setLevel(to);
        Camera mainCamera = ClientAccess.mainCamera(mc);
        mainCamera.attributeProbe().reset();
        mainCamera.attributeProbe().tick(to, player.getEyePosition());
        ((LightmapAccess) mc.gameRenderer).ipreforged$lightExtractor().tick();
        ((GameRendererFogAccess) mc.gameRenderer).ipreforged$fogRenderer()
            .setupFog(mainCamera, mc.options.getEffectiveRenderDistance(), mc.getDeltaTracker(), 0.0F, to);
        *///?} else {
        mc.getBlockEntityRenderDispatcher().setLevel(to);
        ((LightmapAccess) mc.gameRenderer.lightTexture()).ipreforged$setNeedsUpdate(true);
        //?}
        to.getChunkSource().updateViewCenter(SectionPos.blockToSectionCoord(player.getX()),
            SectionPos.blockToSectionCoord(player.getZ()));
        to.getChunkSource().updateViewRadius(listener.ipreforged$getServerChunkRadius());
        mc.hitResult = BlockHitResult.miss(player.getEyePosition(), Direction.UP, player.blockPosition());
        mc.crosshairPickEntity = null;

        WORLDS.put(fromDimension, new RemoteWorld(fromDimension, from.dimension(), from, fromRenderer, fromBuffers, target.kit()));
        mainLevel = to;
        ChunkCompileLimiter.crossed();
    }

    private static void carryPlayer(LocalPlayer player, PortalSnapshot portal) {
        Warp warp = portal.warp();
        double eyeHeight = player.getEyeHeight();
        Traversal.Carried now = Traversal.carry(portal, new Vec3D(player.getX(), player.getY() + eyeHeight, player.getZ()),
            Convert.vec(player.getDeltaMovement()), player.getYRot(), player.getXRot());
        Vec3D previous = warp.applyPoint(new Vec3D(player.xo, player.yo + eyeHeight, player.zo));
        Vec3D older = warp.applyPoint(new Vec3D(player.xOld, player.yOld + eyeHeight, player.zOld));
        double[] lookBefore = LookAngles.throughWarp(warp, player.yRotO, player.xRotO);
        float turn = (float) LookAngles.wrapDegrees(now.yaw() - player.getYRot());
        float turnBefore = (float) LookAngles.wrapDegrees(lookBefore[0] - player.yRotO);
        float yaw = player.getYRot() + turn;
        float pitch = (float) now.pitch();
        float tilt = pitch - player.getXRot();
        float yawBefore = player.yRotO + turnBefore;
        float pitchBefore = (float) lookBefore[1];

        //? if >=1.21.2 {
        /*player.snapTo(now.position().x(), now.position().y() - eyeHeight, now.position().z(), yaw, pitch);
        *///?} else {
        player.moveTo(now.position().x(), now.position().y() - eyeHeight, now.position().z(), yaw, pitch);
        //?}
        player.xo = previous.x();
        player.yo = previous.y() - eyeHeight;
        player.zo = previous.z();
        player.xOld = older.x();
        player.yOld = older.y() - eyeHeight;
        player.zOld = older.z();
        player.yRotO = yawBefore;
        player.xRotO = pitchBefore;
        player.setDeltaMovement(Convert.vec(now.velocity()));
        player.yHeadRot += turn;
        player.yHeadRotO += turnBefore;
        player.yBodyRot += turn;
        player.yBodyRotO += turnBefore;
        player.yBob += turn;
        player.yBobO += turnBefore;
        player.xBob += tilt;
        player.xBobO += tilt;
    }

    private static void placeAt(LocalPlayer player, TravelPayload p) {
        //? if >=1.21.2 {
        /*player.snapTo(p.x(), p.y(), p.z(), p.yaw(), p.pitch());
        *///?} else {
        player.moveTo(p.x(), p.y(), p.z(), p.yaw(), p.pitch());
        //?}
        player.setDeltaMovement(p.velocityX(), p.velocityY(), p.velocityZ());
    }

    private static void confirm(ClientPacketListener connection, TravelPayload p) {
        if (p.teleportId() != TravelPayload.NOTHING_TO_CONFIRM) {
            //? if >=26.3 {
            /*LocalPlayer player = Minecraft.getInstance().player;
            connection.send(new ServerboundAcceptTeleportationPacket(p.teleportId(), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot()));
            *///?} else {
            connection.send(new ServerboundAcceptTeleportationPacket(p.teleportId()));
            //?}
        }
    }

    private static ClientLevel levelOf(Minecraft mc, String dimension) {
        if (mc.level != null && Convert.dimensionId(mc.level.dimension()).equals(dimension)) {
            return mc.level;
        }
        RemoteWorld world = WORLDS.get(dimension);
        return world == null ? null : world.level();
    }

    private static PortalSnapshot findPortal(ClientLevel level, UUID id, LocalPlayer player) {
        for (PortalEntity portal : level.getEntitiesOfClass(PortalEntity.class, player.getBoundingBox().inflate(32.0))) {
            PortalSnapshot snapshot = portal.snapshot();
            if (snapshot != null && snapshot.id().equals(id)) {
                return snapshot;
            }
        }
        return null;
    }

    public static void tick(Minecraft mc) {
        ClientLevel current = mc.level;
        if (current == null) {
            if (!WORLDS.isEmpty()) {
                disposeAll();
            }
            mainLevel = null;
            UNCONFIRMED.clear();
            return;
        }
        if (current != mainLevel) {
            UNCONFIRMED.clear();
            Reforged.LOG.atLevel(Reforged.DIAGNOSTICS ? org.slf4j.event.Level.INFO : org.slf4j.event.Level.DEBUG).log("Own client level changed: {} -> {}",
                mainLevel == null ? "none" : Convert.dimensionId(mainLevel.dimension()), Convert.dimensionId(current.dimension()));
            //? if =1.20.1 {
            /**///?} else {
            RemoteWorld redundant = WORLDS.remove(Convert.dimensionId(current.dimension()));
            if (redundant != null) {
                dispose(redundant);
            }
            //?}
            mainLevel = current;
        }
        for (RemoteWorld world : WORLDS.values()) {
            world.kit().tick();
            try (LevelScope scope = world.scope()) {
                world.level().tickEntities();
                //? if >=1.21.2 {
                /*world.level().update();
                *///?} else {
                world.level().pollLightUpdates();
                //?}
            }
        }
    }

    public static void disposeAll() {
        for (RemoteWorld world : WORLDS.values()) {
            dispose(world);
        }
        WORLDS.clear();
        UNCONFIRMED.clear();
        PortalOpenAnimation.clear();
    }

    private static void dispose(RemoteWorld world) {
        try {
            //? if >=26.3 {
            /*try (LevelScope scope = world.scope()) {
                world.kit().extractor.setLevel(null);
            }
            world.renderer().resetLevelRenderData();
            *///?} else {
            if (RendererCompat.sharedTerrainRenderer()) {
                return;
            }
            world.renderer().setLevel(null);
            //?}
            PARKED.push(new ParkedRenderer(world.renderer(), world.buffers(), world.kit()));
        } catch (RuntimeException e) {
            Reforged.LOG.warn("Error while releasing remote level {}", world.dimension(), e);
            Reforged.PROFILER.reportError("client_levels", e);
        }
    }

    private static RemoteWorld create(Minecraft mc, ClientPacketListener connection, RemoteLevelPayload p) {
        ResourceKey<Level> key = Ids.dimension(p.dimension());
        ResourceKey<DimensionType> typeKey = ResourceKey.create(Registries.DIMENSION_TYPE, Ids.parse(p.dimensionType()));
        //? if >=1.21.2 {
        /*Holder<DimensionType> type = connection.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(typeKey);
        *///?} else {
        Holder<DimensionType> type = connection.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(typeKey);
        //?}
        ClientLevel.ClientLevelData data = new ClientLevel.ClientLevelData(mc.level.getDifficulty(),
            mc.level.getLevelData().isHardcore(), p.flat());
        boolean shared = RendererCompat.sharedTerrainRenderer();
        ParkedRenderer parked = shared ? null : PARKED.poll();
        RenderBuffers buffers = parked != null ? parked.buffers() : newBuffers();
        LevelRenderer renderer = shared ? mc.levelRenderer : parked != null ? parked.renderer() : newRenderer(mc, buffers);
        Kit kit = parked != null ? parked.kit() : new Kit();
        ClientLevel level;
        //? if >=26.3 {
        /*if (kit.extractor == null) {
            kit.extractor = new LevelExtractor(mc, ((LevelRendererStateAccessor) renderer).ipreforged$levelRenderState(), renderer);
        }
        *///?}
        try {
            //? if >=26.3 {
            /*level = new ClientLevel(connection, data, key, type, p.radius(), mc.options.simulationDistance().get(),
                kit.extractor, false, 0L, p.seaLevel());
            *///?} elif >=1.21.2 {
            /*level = new ClientLevel(connection, data, key, type, p.radius(), mc.options.simulationDistance().get(),
                renderer, false, 0L, p.seaLevel());
            *///?} else {
            level = new ClientLevel(connection, data, key, type, p.radius(), mc.options.simulationDistance().get(),
                mc::getProfiler, renderer, false, 0L);
            //?}
        } catch (RuntimeException e) {
            PARKED.push(new ParkedRenderer(renderer, buffers, kit));
            throw e;
        }
        //? if >=26.3 {
        /*kit.extractor.onResourceManagerReload(mc.getResourceManager());
        creatingRenderer = true;
        try (LevelScope scope = LevelScope.enter(level, renderer, kit.extractor)) {
            kit.extractor.setLevel(level);
        } finally {
            creatingRenderer = false;
        }
        *///?} else {
        if (!shared) {
            renderer.onResourceManagerReload(mc.getResourceManager());
            creatingRenderer = true;
            try {
                renderer.setLevel(level);
            } finally {
                creatingRenderer = false;
            }
        }
        //?}
        return new RemoteWorld(p.dimension(), key, level, renderer, buffers, kit);
    }

    private static RenderBuffers newBuffers() {
        //? if >=26.3 {
        /*return new RenderBuffers(SECTION_BUILDERS);
        *///?} elif >=1.21.2 {
        /*// The shared feature dispatcher draws into the main sources; the level pass flushes whatever these return.
        RenderBuffers shared = Minecraft.getInstance().renderBuffers();
        return new RenderBuffers(SECTION_BUILDERS) {
            @Override
            public net.minecraft.client.renderer.MultiBufferSource.BufferSource bufferSource() {
                return shared.bufferSource();
            }

            @Override
            public net.minecraft.client.renderer.MultiBufferSource.BufferSource crumblingBufferSource() {
                return shared.crumblingBufferSource();
            }

            @Override
            public net.minecraft.client.renderer.OutlineBufferSource outlineBufferSource() {
                return shared.outlineBufferSource();
            }
        };
        *///?} elif >=1.21 {
        return new RenderBuffers(SECTION_BUILDERS);
        //?} else {
        /*return new RenderBuffers();
        *///?}
    }

    private static LevelRenderer newRenderer(Minecraft mc, RenderBuffers buffers) {
        //? if >=26.3 {
        /*LevelRenderer renderer = new LevelRenderer(mc.getEntityRenderDispatcher(), mc.getBlockEntityRenderDispatcher(),
            mc.getModelManager(), mc.getTextureManager(), mc.getAtlasManager(), mc.getShaderManager(), mc.gameRenderer,
            mc.getWindow().getWidth(), mc.getWindow().getHeight());
        LevelRendererStateAccessor access = (LevelRendererStateAccessor) renderer;
        access.ipreforged$setLevelRenderState(new LevelRenderState());
        access.ipreforged$setRenderBuffers(buffers);
        return renderer;
        *///?} elif >=1.21.2 {
        /*LevelRenderer renderer = new LevelRenderer(mc, mc.getEntityRenderDispatcher(), mc.getBlockEntityRenderDispatcher(),
            buffers, new GameRenderState(), mc.gameRenderer.getFeatureRenderDispatcher());
        ((LevelRendererStateAccessor) renderer).ipreforged$setOptionsRenderState(mc.gameRenderer.getGameRenderState().optionsRenderState);
        return renderer;
        *///?} else {
        return new LevelRenderer(mc, mc.getEntityRenderDispatcher(), mc.getBlockEntityRenderDispatcher(), buffers);
        //?}
    }
}
