package net.night.ipreforged.client.dev;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.client.view.RemoteLevelManager;
import net.night.ipreforged.client.view.PortalRenderer;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalLightBlock;
import net.night.ipreforged.portal.PortalEntity;
import net.night.ipreforged.server.NetherPortalHandler;
import net.night.ipreforged.server.dev.ModPayloadSender;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
//? if <1.21.2 {
import net.minecraft.world.level.GameRules;
//?}

public final class DevSmokeTest {

    private static final String SCENARIO = System.getProperty("ipreforged.devtest", "false");
    private static final boolean WATCH = SCENARIO.equals("watch");
    private static final boolean ENABLED = !SCENARIO.equals("false") && !WATCH;
    private static boolean shotAfterSwitch;
    private static final boolean MOBPONG = SCENARIO.equals("mobpong");
    private static final boolean QUICKPONG = SCENARIO.equals("quickpong");
    private static final int LOST = -1;
    private static boolean badMatrix;
    private static final boolean STRIP = SCENARIO.equals("strip");
    private static final boolean NETHERPONG = SCENARIO.equals("netherpong") || MOBPONG || QUICKPONG || STRIP;
    private static final boolean TWIN = SCENARIO.equals("twin");
    private static final boolean MOBS = SCENARIO.equals("mobs");
    /** "mod/<frame block>/<portal block>/<upright|flat>/<dimension>": a portal as another mod leaves it after lighting it. */
    private static final String[] MOD = SCENARIO.matches("(mod|convert|added)/.*")
        ? SCENARIO.substring(SCENARIO.indexOf('/') + 1).split("/") : helperPortal();
    /** "convert/..." with the same parts: the portal stands untouched until "/ipr convert" is used on it. */
    private static final boolean CONVERT = SCENARIO.startsWith("convert/");
    /** "added/..." with the same parts: "/ipr portals add" makes the block known before the portal is lit. */
    private static final boolean ADDED = SCENARIO.startsWith("added/");
    /** "helper/<upright|flat>/<dimension>": a Portal Helper frame, its destination picked and lit by real clicks. */
    private static final boolean HELPER = SCENARIO.startsWith("helper/");
    /** Walks sideways past the portal, then through it, without turning; every frame is recorded. */
    private static final boolean SIDE = SCENARIO.equals("side");
    /** Walks past the portal on foot, then goes through it with the camera behind the player and back with it in front. */
    private static final boolean CAMERA = SCENARIO.equals("camera");
    private static final boolean FLAT = MOD != null && MOD[2].equals("flat");
    /** With Infinite Dimensions: a book thrown into the lit frame turns it into a portal to the dimension it names. */
    private static final boolean BOOK = SCENARIO.equals("book");
    private static final boolean NETHER = SCENARIO.equals("nether") || BOOK || SIDE || CAMERA || NETHERPONG || TWIN || MOBS;
    private static final boolean RETURN = SCENARIO.equals("return");
    private static final boolean RESUME = SCENARIO.equals("resume");
    private static final boolean WALK = SCENARIO.equals("walk");
    private static final boolean INSIDE = SCENARIO.equals("inside");
    private static final boolean RELIGHT = SCENARIO.equals("relight");
    private static final boolean HUB = SCENARIO.equals("hub");
    private static final int HUB_SPAN = hubSpan();
    private static final List<String> VIEW_STATS = new ArrayList<>();
    private static List<String> lastViewStats = List.of();
    private static final int SWEEP = 72;
    private static int sweepTicks;
    private static final boolean TO_OVERWORLD = RETURN || RESUME || WALK || INSIDE || RELIGHT;
    private static final boolean FRAME = NETHER || TO_OVERWORLD || MOD != null;
    private static final boolean PINGPONG = SCENARIO.equals("pingpong") || NETHERPONG;
    private static final int CROSSINGS = STRIP ? 6 : 40;
    private static final int STOP = 7;
    private static final int RELIT = 10;

    private static int crossings;
    private static int sinceCrossing;
    private static int direction = 1;
    private static boolean flipPending;
    private static Level lastLevel;

    private static String pendingShot;
    private static int stage;
    private static int ticks;
    private static int life;
    private static boolean pausedOnLostFocus = true;
    private static final Set<String> screensDuringCrossing = new LinkedHashSet<>();

    private DevSmokeTest() {
    }

    public static boolean enabled() {
        return ENABLED;
    }

    public static void firstFrameAfterTravel(Minecraft mc) {
        if (ENABLED && !shotAfterSwitch) {
            shotAfterSwitch = true;
            shot(mc, "ipr-devtest-3-first-frame-after-switch.png");
        }
    }

    /** Portals only line up with their frame when the loader hands over the camera's own matrix, not the projection. */
    public static void checkCameraMatrix(Matrix4f matrix) {
        if (ENABLED && !badMatrix && (Math.abs(matrix.determinant3x3() - 1.0F) > 0.01F || Math.abs(matrix.m23()) > 0.01F)) {
            badMatrix = true;
            log("FAILED: the matrix given to the portal views is not the camera's: " + matrix);
        }
    }

    public static void tick(Minecraft mc) {
        if (!ENABLED) {
            return;
        }
        ticks++;
        ApiTest.listen();
        if (++life % 100 == 0) {
            Runtime rt = Runtime.getRuntime();
            log("heartbeat (stage " + stage + ", heap " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + "/"
                + (rt.maxMemory() >> 20) + " MB)");
        }
        if (stage > 1 && stage != LOST && mc.player == null
            && ClientAccess.screen(mc) instanceof DisconnectedScreen screen) {
            log("FAILED: lost the connection: " + screen.getNarrationMessage().getString());
            stage = LOST;
            mc.stop();
            return;
        }
        switch (stage) {
            case 0 -> {
                boolean idle = mc.level == null && !ClientAccess.overlayShown(mc) && ClientAccess.screen(mc) != null;
                if (!idle) {
                    ticks = 0;
                } else if (ticks > 40) {
                    mc.options.onboardAccessibility = false;
                    pausedOnLostFocus = mc.options.pauseOnLostFocus;
                    mc.options.pauseOnLostFocus = false;
                    if (RESUME) {
                        resumeWorld(mc);
                    } else {
                        log("creating test world (screen: " + ClientAccess.screen(mc).getClass().getSimpleName() + ")");
                        createWorld(mc);
                        next();
                    }
                }
            }
            case 1 -> {
                if (mc.level != null && mc.player != null && ClientAccess.screen(mc) == null && ticks > 80) {
                    log("in world at " + mc.player.position());
                    RpcClientTest.start();
                    command(mc, "time set day");
                    command(mc, "weather clear");
                    //? if >=1.21.2 {
                    /*command(mc, "gamerule advance_time false");
                    command(mc, "gamerule advance_weather false");
                    *///?} else {
                    command(mc, "gamerule doDaylightCycle false");
                    command(mc, "gamerule doWeatherCycle false");
                    //?}
                    if (RETURN || RELIGHT || WALK || INSIDE || HUB || (RESUME && mc.level.dimension() != Level.NETHER)) {
                        command(mc, "execute in minecraft:the_nether run tp @s 0 100 0 0 0");
                    } else if (RESUME) {
                        mc.player.setYRot(0.0F);
                        mc.player.setXRot(0.0F);
                    } else {
                        command(mc, "tp @s ~ 200 ~ 0 0");
                    }
                    next();
                }
            }
            case 2 -> {
                boolean ready = TO_OVERWORLD || HUB
                    ? mc.level.dimension() == Level.NETHER && ClientAccess.screen(mc) == null && ticks > 60
                    : mc.player.getY() > 190;
                if (ready && HUB) {
                    fly(mc);
                    buildHub(mc);
                    next();
                } else if (ready && (WALK || INSIDE)) {
                    fly(mc);
                    command(mc, "fill ~-3 ~-1 ~-3 ~4 ~-1 ~7 netherrack");
                    command(mc, "fill ~-3 ~ ~-3 ~4 ~5 ~7 air");
                    command(mc, "fill ~-1 ~-1 ~2 ~2 ~4 ~2 obsidian");
                    command(mc, "fill ~ ~ ~2 ~1 ~3 ~2 air");
                    command(mc, "setblock ~ ~ ~2 fire");
                    next();
                } else if (ready) {
                    fly(mc);
                    if (TO_OVERWORLD) {
                        command(mc, "fill ~-2 ~-3 ~-3 ~3 ~4 ~6 air");
                    }
                    if (MOD != null) {
                        if (ADDED) {
                            command(mc, "ipr portals add " + MOD[1].replace('.', ':') + " " + MOD[3].replace('.', ':'));
                        }
                        buildModPortal(mc);
                    } else if (TWIN) {
                        BlockPos base = mc.player.blockPosition();
                        command(mc, "fill " + at(base, -1, -2, 2) + " " + at(base, 5, 3, 2) + " obsidian");
                        command(mc, "fill " + at(base, 0, -1, 2) + " " + at(base, 1, 2, 2) + " air");
                        command(mc, "fill " + at(base, 3, -1, 2) + " " + at(base, 4, 2, 2) + " air");
                        command(mc, "setblock " + at(base, 0, -1, 2) + " fire");
                        command(mc, "setblock " + at(base, 3, -1, 2) + " fire");
                    } else if (FRAME) {
                        BlockPos base = mc.player.blockPosition();
                        command(mc, "fill " + at(base, -1, -2, 2) + " " + at(base, 2, 3, 2) + " obsidian");
                        command(mc, "fill " + at(base, 0, -1, 2) + " " + at(base, 1, 2, 2) + " air");
                        command(mc, "setblock " + at(base, 0, -1, 2) + " fire");
                    } else {
                        command(mc, "ipr make 3 4 minecraft:the_end 0 80 0 true true");
                    }
                    next();
                } else if (ticks > 200) {
                    log("FAILED: teleport to open air did not happen");
                    stage = STOP;
                    ticks = 0;
                }
            }
            case 3 -> {
                if (FRAME && !HUB && !INSIDE && ticks == (BOOK || HELPER ? 520 : 220)) {
                    sendModPacket(mc);
                }
                if (BOOK && ticks == 100) {
                    command(mc, "summon item ~1 ~0.5 ~1.2 {Item:{id:\"minecraft:writable_book\",count:1,components:{"
                        + "\"minecraft:writable_book_content\":{pages:[{raw:\"ipreforged\"}]}}},Motion:[0.0,0.1,0.35],PickupDelay:200}");
                }
                if (HELPER) {
                    useHelper(mc);
                }
                if (CONVERT && ticks == 60) {
                    log(portalsNearby(mc) == 0 ? "convert: the portal is still the game's own"
                        : "FAILED: convert: the portal was taken over without being asked for");
                    command(mc, "ipr convert" + (MOD[3].equals("minecraft.the_nether") ? "" : " " + MOD[3].replace('.', ':')));
                    command(mc, "ipr portals list");
                }
                if (FLAT && ticks == 260) {
                    mc.player.setYRot(0.0F);
                    mc.player.setXRot(50.0F);
                }
                if (MOBPONG && ticks == 100) {
                    summonCrowds(mc);
                }
                if (MOBS && ticks == 100) {
                    summonFarSide(mc);
                } else if (MOBS && (ticks == 200 || ticks == 290)) {
                    countFarSide(ticks == 290);
                }
                if (!(WALK || INSIDE)) {
                    fly(mc);
                } else {
                    if (ticks == 20) {
                        mc.player.getAbilities().flying = false;
                        mc.player.onUpdateAbilities();
                    }
                    mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, 0);
                    if (ticks == 120) {
                        changeFarSide(mc);
                    } else if (ticks == 240) {
                        checkFarSide(mc);
                    }
                }
                if (TWIN && ticks == 250) {
                    command(mc, "tp @s ~2 ~ ~-3 0 0");
                }
                if (HUB && ticks % 100 == 0) {
                    log("hub views: " + lastViewStats);
                }
                if (MOBS && ticks >= 300 && ticks % 100 == 0) {
                    logFarSideWork(mc);
                }
                if (ticks > (HUB || BOOK || MOBS || HELPER ? 600 : 300)) {
                    log("before crossing: remote levels=" + RemoteLevelManager.count() + ", views last frame=" + PortalRenderer.viewsLastFrame()
                        + ", portals nearby=" + portalsNearby(mc));
                    if (FRAME) {
                        log("light here: " + portalLight(mc));
                    }
                    if (HUB) {
                        log(hubCheck());
                    }
                    shot(mc, "ipr-devtest-1-portal.png");
                    if (TWIN || HUB) {
                        stage = STOP;
                        ticks = 0;
                    } else {
                        next();
                    }
                }
            }
            case 4 -> {
                if (INSIDE) {
                    insideSweep(mc);
                    return;
                }
                if (PINGPONG) {
                    pingPong(mc);
                    return;
                }
                if (SIDE) {
                    walkSideways(mc);
                    return;
                }
                if (CAMERA) {
                    walkWithCamera(mc);
                    return;
                }
                if (FLAT) {
                    stepIntoPool(mc);
                } else if (!WALK) {
                    fly(mc);
                }
                if (ClientAccess.screen(mc) != null) {
                    screensDuringCrossing.add(ClientAccess.screen(mc).getClass().getSimpleName());
                }
                if (MOD != null ? Convert.dimensionId(mc.level.dimension()).equals(MOD[3].replace('.', ':'))
                    : BOOK ? Convert.dimensionId(mc.level.dimension()).startsWith("infinity:")
                    : mc.level.dimension() == (TO_OVERWORLD ? Level.OVERWORLD : NETHER ? Level.NETHER : Level.END)) {
                    log("crossed into " + Convert.dimensionId(mc.level.dimension()) + " at " + mc.player.position()
                        + ", chunks ready there: " + mc.level.getChunkSource().getLoadedChunksCount());
                    log(screensDuringCrossing.isEmpty() ? "seamless: no screen shown while crossing"
                        : "FAILED: screens shown while crossing: " + screensDuringCrossing);
                    next();
                } else if (ticks <= 60 && !FLAT) {
                    mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, WALK ? 0.05 : 0.25);
                } else if (ticks > 400) {
                    log("FAILED: did not cross (now in " + Convert.dimensionId(mc.level.dimension())
                        + " at " + mc.player.position() + ")");
                    stage = STOP;
                    ticks = 0;
                }
            }
            case 5 -> {
                if (WALK && sweepTicks < 2 * SWEEP + 4) {
                    sweepTicks++;
                    double step = sweepTicks > SWEEP && sweepTicks <= SWEEP + 4 ? 0.025 : 0.0;
                    mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, step);
                    mc.player.setYRot(sweepTicks * (360.0F / SWEEP));
                    mc.player.setXRot(sweepTicks % 3 == 0 ? 30.0F : sweepTicks % 3 == 1 ? -30.0F : 0.0F);
                    if (sweepTicks == 2 * SWEEP + 4) {
                        log("camera sweep at the portal done (" + sweepTicks + " frames)");
                        mc.player.setYRot(0.0F);
                        mc.player.setXRot(0.0F);
                    }
                    ticks = 0;
                    return;
                }
                if (!WALK) {
                    fly(mc);
                }
                double push = ticks <= 6 ? 0.25 : 0.0;
                mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, push);
                if (WALK && ticks == 5) {
                    shot(mc, "ipr-devtest-4-ahead-later.png");
                }
                if (MOBS && ticks == 7) {
                    lookAtNearest(mc, "item");
                }
                if (MOBS && ticks == 8) {
                    shot(mc, "ipr-devtest-4-mobs-after-crossing.png");
                }
                if (ticks == 10) {
                    mc.player.setYRot(180.0F);
                    mc.player.setXRot(0.0F);
                }
                if (ticks > 60) {
                    log("after crossing: remote levels=" + RemoteLevelManager.count() + ", views last frame=" + PortalRenderer.viewsLastFrame()
                        + ", portals nearby=" + portalsNearby(mc));
                    if (MOBS) {
                        checkAfterCrossing(mc);
                    }
                    shot(mc, "ipr-devtest-2-way-back.png");
                    if (FRAME) {
                        log("light there: " + portalLight(mc));
                        command(mc, "fill ~-4 ~-4 ~-4 ~4 ~4 ~4 air replace " + (MOD == null ? "obsidian" : MOD[0].replace('.', ':')));
                    }
                    next();
                }
            }
            case 6 -> {
                if (!FRAME) {
                    next();
                } else if (ticks > 60 && (ticks > 300 || portalsNearby(mc) + gateLightsNearby(mc) == 0)) {
                    int left = portalsNearby(mc);
                    log("frame broken " + ticks + " ticks ago");
                    log(left == 0 ? "frame broken: the portal is gone" : "FAILED: frame broken but " + left + " portal(s) remain");
                    int lights = gateLightsNearby(mc);
                    log(lights == 0 ? "frame broken: its light is gone" : "FAILED: frame broken but " + lights + " light block(s) remain");
                    if (RETURN) {
                        log("holding the client thread for 10 s (stall watchdog check)");
                        try {
                            Thread.sleep(10_000L);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    if (RELIGHT) {
                        stage = RELIT;
                        ticks = 0;
                    } else {
                        next();
                    }
                }
            }
            case RELIT -> {
                fly(mc);
                if (ticks == 1) {
                    command(mc, "tp @s ~4 100 ~ 180 0");
                } else if (ticks == 5) {
                    command(mc, "fill ~-2 ~-3 ~-5 ~3 ~4 ~1 air");
                    command(mc, "fill ~-1 ~-2 ~-2 ~2 ~3 ~-2 obsidian");
                    command(mc, "fill ~ ~-1 ~-2 ~1 ~2 ~-2 air");
                    command(mc, "setblock ~ ~-1 ~-2 fire");
                    log("lit a new frame next to the broken one");
                } else if (ticks > 300) {
                    log("relit: remote levels=" + RemoteLevelManager.count() + ", views last frame=" + PortalRenderer.viewsLastFrame()
                        + ", portals nearby=" + portalsNearby(mc));
                    log("light here: " + portalLight(mc));
                    shot(mc, "ipr-devtest-5-relit-portal.png");
                    next();
                }
            }
            case RELIT + 1 -> {
                fly(mc);
                if (mc.level.dimension() == Level.NETHER) {
                    log("crossed the new portal into " + Convert.dimensionId(mc.level.dimension()) + " at " + mc.player.position());
                    next();
                } else if (ticks <= 60) {
                    mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, -0.25);
                } else if (ticks > 400) {
                    log("FAILED: did not cross the new portal (now in " + Convert.dimensionId(mc.level.dimension())
                        + " at " + mc.player.position() + ")");
                    stage = STOP;
                    ticks = 0;
                }
            }
            case RELIT + 2 -> {
                fly(mc);
                Vec3 look = mc.player.getLookAngle();
                double push = ticks <= 6 ? 0.25 : 0.0;
                mc.player.setDeltaMovement(look.x * push, mc.player.getDeltaMovement().y, look.z * push);
                if (ticks == 8) {
                    shot(mc, "ipr-devtest-6-relit-ahead.png");
                } else if (ticks == 10) {
                    mc.player.setYRot(mc.player.getYRot() + 180.0F);
                    mc.player.setXRot(0.0F);
                } else if (ticks > 60) {
                    log("after the new portal: remote levels=" + RemoteLevelManager.count() + ", views last frame="
                        + PortalRenderer.viewsLastFrame() + ", portals nearby=" + portalsNearby(mc));
                    shot(mc, "ipr-devtest-7-relit-way-back.png");
                    stage = STOP;
                    ticks = 0;
                }
            }
            case 7 -> {
                if (ticks == 1) {
                    if (ADDED) {
                        command(mc, "ipr portals list");
                        command(mc, "ipr portals remove " + MOD[1].replace('.', ':'));
                    }
                    command(mc, "nightlib info " + Reforged.MOD_ID);
                }
                if (ticks > (PINGPONG ? 70 : 20)) {
                    RpcClientTest.finish();
                    ApiTest.finish(switch (SCENARIO) {
                        case "nether" -> List.of("created", "before minecraft:the_nether", "after minecraft:the_nether",
                            "removed FRAME_BROKEN");
                        case "true", "" -> List.of("created", "before minecraft:the_end", "after minecraft:the_end");
                        default -> List.of();
                    });
                    if (modPacketSent) {
                        ModPayloadTest.finish();
                    }
                    log("done, stopping the client");
                    mc.options.pauseOnLostFocus = pausedOnLostFocus;
                    mc.stop();
                    next();
                }
            }
            default -> {
            }
        }
    }

    private static void createWorld(Minecraft mc) {
        String name = "ipr-devtest-" + System.currentTimeMillis();
        WorldOptions options = new WorldOptions(20261126L, false, false);
        //? if >=1.21.2 {
        /*LevelSettings settings = new LevelSettings("ipr-devtest", GameType.CREATIVE,
            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createNormalWorldDimensions, ClientAccess.screen(mc));
        *///?} elif =1.21.1 {
        LevelSettings settings = new LevelSettings("ipr-devtest", GameType.CREATIVE, false, Difficulty.PEACEFUL,
            true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createNormalWorldDimensions, ClientAccess.screen(mc));
        //?} else {
        /*LevelSettings settings = new LevelSettings("ipr-devtest", GameType.CREATIVE, false, Difficulty.PEACEFUL,
            true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createNormalWorldDimensions);
        *///?}
    }

    private static void pingPong(Minecraft mc) {
        fly(mc);
        if (lastLevel == null) {
            lastLevel = mc.level;
            mc.player.setYRot(0.0F);
        }
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            crossings++;
            sinceCrossing = 0;
            flipPending = true;
            if (crossings % 10 == 0) {
                log("ping-pong: " + crossings + " crossings, now in " + Convert.dimensionId(mc.level.dimension())
                    + ", remote levels=" + RemoteLevelManager.count() + ", views last frame=" + PortalRenderer.viewsLastFrame());
            }
            if (crossings >= CROSSINGS) {
                mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, 0);
                log(screensDuringCrossing.isEmpty() ? "ping-pong done: " + crossings + " seamless crossings"
                    : "FAILED: screens shown while crossing: " + screensDuringCrossing);
                stage = STOP;
                ticks = 0;
                return;
            }
        }
        if (ClientAccess.screen(mc) != null) {
            screensDuringCrossing.add(ClientAccess.screen(mc).getClass().getSimpleName());
        }
        sinceCrossing++;
        if (flipPending && sinceCrossing > (QUICKPONG ? 0 : 6)) {
            flipPending = false;
            direction = -direction;
            mc.player.setYRot(direction > 0 ? 0.0F : 180.0F);
        }
        mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, 0.25 * direction);
        if (sinceCrossing > 200) {
            log("FAILED: ping-pong stuck after " + crossings + " crossings in " + Convert.dimensionId(mc.level.dimension())
                + " at " + mc.player.position());
            stage = STOP;
            ticks = 0;
        }
    }

    private static final double[] INSIDE_DISTANCES = {0.3, 0.07, 0.045, 0.025, 0.01, 0.003};
    private static final float[] INSIDE_TURNS = {-85, -65, -45, -25, -10, 0, 10, 25, 45, 65, 85};
    private static final float[] INSIDE_PITCHES = {0, 35};
    private static final double[] INSIDE_SIDES = {0.0, 0.7};
    private static final int INSIDE_HOLD = 3;
    private static PortalSnapshot insidePortal;
    private static int insidePose = -1;
    private static int insideHold;
    private static boolean guiWasHidden;
    private static String insideName;

    private static void insideSweep(Minecraft mc) {
        if (insidePortal == null) {
            Vec3D eye = Convert.vec(mc.player.getEyePosition());
            String here = Convert.dimensionId(mc.level.dimension());
            for (PortalEntity entity : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(8.0))) {
                PortalSnapshot s = entity.snapshot();
                if (s != null && s.isInFront(eye) && !s.targetDimension().equals(here)
                    && (insidePortal == null || s.distanceTo(eye) < insidePortal.distanceTo(eye))) {
                    insidePortal = s;
                }
            }
            if (insidePortal == null) {
                log("FAILED: no portal in front to stand in");
                stage = STOP;
                ticks = 0;
                return;
            }
            guiWasHidden = ClientAccess.hudHidden(mc);
            ClientAccess.setHudHidden(mc, true);
            fly(mc);
        }
        mc.player.setDeltaMovement(0, 0, 0);
        if (insideHold > 0) {
            if (--insideHold == 0) {
                shot(mc, insideName);
            }
            return;
        }
        int poses = INSIDE_DISTANCES.length * INSIDE_TURNS.length * INSIDE_PITCHES.length * INSIDE_SIDES.length;
        if (++insidePose >= poses) {
            ClientAccess.setHudHidden(mc, guiWasHidden);
            log("inside: " + poses + " poses done");
            stage = STOP;
            ticks = 0;
            return;
        }
        int k = insidePose;
        double side = INSIDE_SIDES[k % INSIDE_SIDES.length];
        k /= INSIDE_SIDES.length;
        float pitch = INSIDE_PITCHES[k % INSIDE_PITCHES.length];
        k /= INSIDE_PITCHES.length;
        float turn = INSIDE_TURNS[k % INSIDE_TURNS.length];
        k /= INSIDE_TURNS.length;
        double distance = INSIDE_DISTANCES[k];

        PortalSnapshot p = insidePortal;
        Rect2D b = p.shape().bounds();
        Vec3D eye = p.frame().toWorld((b.minU() + b.maxU()) / 2.0 + side, b.minV() + mc.player.getEyeHeight(), 0)
            .addScaled(p.plane().normal(), distance);
        double feetY = eye.y() - mc.player.getEyeHeight();
        mc.player.setPos(eye.x(), feetY, eye.z());
        mc.player.xo = eye.x();
        mc.player.yo = feetY;
        mc.player.zo = eye.z();
        mc.player.xOld = eye.x();
        mc.player.yOld = feetY;
        mc.player.zOld = eye.z();
        Vec3D in = p.plane().normal().negate();
        float yaw = (float) Math.toDegrees(Math.atan2(-in.x(), in.z())) + turn;
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.yHeadRot = yaw;
        mc.player.yHeadRotO = yaw;
        mc.player.yBodyRot = yaw;
        mc.player.yBodyRotO = yaw;

        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        Vec3D look = new Vec3D(-Math.sin(yawRad) * Math.cos(pitchRad), -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad));
        double towards = -look.dot(p.plane().normal());
        boolean through = towards > 1.0e-9 && p.projectsInside(eye.addScaled(look, p.plane().signedDistance(eye) / towards));
        insideName = String.format(java.util.Locale.ROOT, "ipr-inside-d%04d-t%+03d-p%02d-s%02d.png",
            Math.round(distance * 10000), (int) turn, (int) pitch, Math.round(side * 10));
        log(String.format(java.util.Locale.ROOT, "inside pose %d: %.4f from the surface, turned %+.0f, pitch %.0f, %.1f aside; middle %s (%s)",
            insidePose, p.plane().signedDistance(eye), turn, pitch, side, through ? "through the opening" : "beside or away", insideName));
        insideHold = INSIDE_HOLD;
    }

    private static void summonCrowds(Minecraft mc) {
        for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
            PortalSnapshot s = portal.snapshot();
            if (s == null || !s.isInFront(Convert.vec(mc.player.getEyePosition()))) {
                continue;
            }
            Rect2D b = s.shape().bounds();
            double centreU = (b.minU() + b.maxU()) / 2.0;
            for (int i = 0; i < 40; i++) {
                double side = i % 2 == 0 ? -1.0 : 1.0;
                double u = centreU + side * (b.width() / 2.0 + 2.0 + (i / 2 % 4) * 1.2);
                double depth = (i / 8) * 1.5 - 3.0;
                Vec3D here = s.frame().toWorld(u, b.minV() + 0.1, depth);
                Vec3D there = s.warp().applyPoint(here);
                command(mc, String.format(java.util.Locale.ROOT,
                    "summon minecraft:pig %.1f %.1f %.1f {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b}",
                    here.x(), here.y(), here.z()));
                command(mc, String.format(java.util.Locale.ROOT,
                    "execute in %s run summon minecraft:zombified_piglin %.1f %.1f %.1f {NoAI:1b,PersistenceRequired:1b,Invulnerable:1b}",
                    s.targetDimension(), there.x(), there.y(), there.z()));
            }
            log("summoned 40 mobs on each side of the portal");
            return;
        }
        log("FAILED: no portal in front to put the crowds around");
    }

    private static String mobsDimension;
    private static Vec3D mobsCentre;
    private static Vec3 batSeen;
    private static Vec3 pigLeftBehind;

    private static void summonFarSide(Minecraft mc) {
        for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
            PortalSnapshot s = portal.snapshot();
            if (s == null || !s.isInFront(Convert.vec(mc.player.getEyePosition()))) {
                continue;
            }
            Rect2D b = s.shape().bounds();
            Vec3D bottom = s.warp().applyPoint(s.frame().toWorld((b.minU() + b.maxU()) / 2.0, b.minV(), 0.0));
            Vec3D into = s.warp().applyDirection(s.frame().normal()).negate();
            boolean alongX = Math.abs(into.x()) > 0.5;
            Vec3D side = alongX ? Vec3D.UNIT_Z : Vec3D.UNIT_X;
            Vec3D near = bottom.addScaled(into, 1.5);
            Vec3D far = bottom.addScaled(into, 9.5);
            int y = (int) Math.floor(bottom.y() + 0.01);
            int x1 = alongX ? (int) Math.floor(Math.min(near.x(), far.x())) : (int) Math.floor(bottom.x()) - 3;
            int x2 = alongX ? (int) Math.floor(Math.max(near.x(), far.x())) : (int) Math.floor(bottom.x()) + 3;
            int z1 = alongX ? (int) Math.floor(bottom.z()) - 3 : (int) Math.floor(Math.min(near.z(), far.z()));
            int z2 = alongX ? (int) Math.floor(bottom.z()) + 3 : (int) Math.floor(Math.max(near.z(), far.z()));
            String in = "execute in " + s.targetDimension() + " run ";
            command(mc, in + "fill " + x1 + " " + y + " " + z1 + " " + x2 + " " + (y + 5) + " " + z2 + " air");
            command(mc, in + "fill " + x1 + " " + (y - 1) + " " + z1 + " " + x2 + " " + (y - 1) + " " + z2 + " minecraft:netherrack");
            Vec3D cageA = bottom.addScaled(into, 6.0).addScaled(side, -2.0);
            Vec3D cageB = bottom.addScaled(into, 9.0).addScaled(side, 2.0);
            command(mc, in + "fill " + (int) Math.floor(cageA.x()) + " " + (y + 1) + " " + (int) Math.floor(cageA.z()) + " "
                + (int) Math.floor(cageB.x()) + " " + (y + 4) + " " + (int) Math.floor(cageB.z()) + " minecraft:glass hollow");
            Vec3D pig = bottom.addScaled(into, 4.0);
            Vec3D bat = bottom.addScaled(into, 7.5).add(0, 2.5, 0);
            Vec3D item = bottom.addScaled(into, 3.0).addScaled(side, 1.0).add(0, 0.5, 0);
            //? if >=1.21 {
            String diamond = "{Item:{id:\"minecraft:diamond\",count:1},PickupDelay:32767,NoGravity:1b}";
            //?} else {
            /*String diamond = "{Item:{id:\"minecraft:diamond\",Count:1b},PickupDelay:32767,NoGravity:1b}";
            *///?}
            command(mc, String.format(java.util.Locale.ROOT, "%ssummon minecraft:pig %.2f %.2f %.2f {NoAI:1b,PersistenceRequired:1b}",
                in, pig.x(), pig.y(), pig.z()));
            command(mc, String.format(java.util.Locale.ROOT, "%ssummon minecraft:bat %.2f %.2f %.2f {PersistenceRequired:1b}",
                in, bat.x(), bat.y(), bat.z()));
            command(mc, String.format(java.util.Locale.ROOT, "%ssummon minecraft:item %.2f %.2f %.2f %s",
                in, item.x(), item.y(), item.z(), diamond));
            command(mc, "summon minecraft:pig ~ ~ ~-6 {NoAI:1b,NoGravity:1b,PersistenceRequired:1b}");
            mobsDimension = s.targetDimension();
            mobsCentre = pig;
            pigLeftBehind = mc.player.position().add(0, 0, -6);
            log("summoned a pig, a bat and an item beyond the portal (around " + pig + ") and a pig behind the player");
            return;
        }
        log("FAILED: no portal in front to put mobs behind");
    }

    private static void countFarSide(boolean last) {
        RemoteLevelManager.RemoteWorld far = mobsDimension == null ? null : RemoteLevelManager.get(mobsDimension);
        if (far == null) {
            log("FAILED: no client level for the far side of the portal");
            return;
        }
        AABB box = new AABB(mobsCentre.x() - 24, mobsCentre.y() - 24, mobsCentre.z() - 24,
            mobsCentre.x() + 24, mobsCentre.y() + 24, mobsCentre.z() + 24);
        List<Entity> pigs = far.level().getEntities((Entity) null, box, e -> is(e, "pig"));
        List<Entity> bats = far.level().getEntities((Entity) null, box, e -> is(e, "bat"));
        List<Entity> items = far.level().getEntities((Entity) null, box, e -> is(e, "item"));
        log("beyond the portal the client holds " + pigs.size() + " pig, " + bats.size() + " bat, " + items.size() + " item");
        if (pigs.size() != 1 || bats.size() != 1 || items.size() != 1) {
            log("FAILED: expected one pig, one bat and one item beyond the portal");
            return;
        }
        var server = Minecraft.getInstance().getSingleplayerServer();
        var serverLevel = server == null ? null : server.getLevel(far.key());
        for (Entity e : List.of(pigs.get(0), bats.get(0), items.get(0))) {
            Entity there = serverLevel == null ? null : serverLevel.getEntity(e.getId());
            log(String.format(java.util.Locale.ROOT, "  %s #%d client %.2f %.2f %.2f, server %s, ticks %d, invisible %s%s",
                e.getType().toShortString(), e.getId(), e.getX(), e.getY(), e.getZ(),
                there == null ? "none" : String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", there.getX(), there.getY(), there.getZ()),
                e.tickCount, e.isInvisible(), e instanceof ItemEntity item ? ", holds " + item.getItem() : ""));
        }
        if (!last) {
            batSeen = bats.get(0).position();
            return;
        }
        double moved = batSeen == null ? 0.0 : bats.get(0).position().distanceTo(batSeen);
        log(String.format(java.util.Locale.ROOT, "the bat beyond the portal moved %.2f blocks in 90 ticks", moved));
        // It may well hang asleep: what counts is that it is where the server has it.
        Entity bat = serverLevel == null ? null : serverLevel.getEntity(bats.get(0).getId());
        if (bat != null && bat.position().distanceTo(bats.get(0).position()) > 1.5) {
            log("FAILED: the bat beyond the portal is not where the server has it");
        }
    }

    private static boolean is(Entity entity, String type) {
        return entity.getType().toShortString().equals(type);
    }

    private static void lookAtNearest(Minecraft mc, String type) {
        Entity target = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (is(e, type) && (target == null || e.distanceToSqr(mc.player) < target.distanceToSqr(mc.player))) {
                target = e;
            }
        }
        if (target != null) {
            Vec3 eye = mc.player.getEyePosition();
            double dx = target.getX() - eye.x;
            double dy = target.getY() - eye.y;
            double dz = target.getZ() - eye.z;
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            mc.player.setXRot((float) Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        }
    }

    private static void checkAfterCrossing(Minecraft mc) {
        AABB around = mc.player.getBoundingBox().inflate(32.0);
        int pigs = mc.level.getEntities((Entity) null, around, e -> is(e, "pig")).size();
        int bats = mc.level.getEntities((Entity) null, around, e -> is(e, "bat")).size();
        int items = mc.level.getEntities((Entity) null, around, e -> is(e, "item")).size();
        log("after crossing the client holds " + pigs + " pig, " + bats + " bat, " + items + " item around the player");
        if (pigs != 1 || bats != 1 || items != 1) {
            log("FAILED: expected exactly one pig, one bat and one item here after crossing");
        }
        var server = mc.getSingleplayerServer();
        var serverLevel = server == null ? null : server.getLevel(mc.level.dimension());
        if (serverLevel != null) {
            int stale = 0;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e != mc.player && serverLevel.getEntity(e.getId()) == null) {
                    stale++;
                }
            }
            log(stale == 0 ? "no stale entities on the client" : "FAILED: the client holds " + stale + " entities the server does not");
        }
        RemoteLevelManager.RemoteWorld back = RemoteLevelManager.get("minecraft:overworld");
        int behind = back == null || pigLeftBehind == null ? -1 : back.level().getEntities((Entity) null,
            new AABB(pigLeftBehind.x - 4, pigLeftBehind.y - 4, pigLeftBehind.z - 4, pigLeftBehind.x + 4, pigLeftBehind.y + 4,
                pigLeftBehind.z + 4), e -> is(e, "pig")).size();
        log("the side left behind shows " + behind + " pig");
        if (behind != 1) {
            log("FAILED: expected the pig left behind in the view back");
        }
    }

    private static boolean modPacketSent;

    private static void sendModPacket(Minecraft mc) {
        if (mc.getSingleplayerServer() == null) {
            return;
        }
        for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
            PortalSnapshot s = portal.snapshot();
            if (s != null && s.isInFront(Convert.vec(mc.player.getEyePosition()))
                && RemoteLevelManager.get(s.targetDimension()) != null) {
                Vec3D exit = s.exitOrigin();
                modPacketSent = true;
                Vec3D ahead = exit.sub(s.warp().applyDirection(s.frame().normal()).mul(3.0));
                mc.getSingleplayerServer().execute(() -> ModPayloadSender.placeFacade(mc.getSingleplayerServer(),
                    s.targetDimension(), BlockPos.containing(ahead.x(), ahead.y() + 1.0, ahead.z())));
                mc.getSingleplayerServer().execute(() -> ModPayloadSender.send(mc.getSingleplayerServer(), s.targetDimension(),
                    BlockPos.containing(exit.x(), exit.y(), exit.z())));
                return;
            }
        }
        log("FAILED: mod packets: no portal nearby shows another level");
    }

    private static void buildModPortal(Minecraft mc) {
        String frame = MOD[0].replace('.', ':');
        String portal = MOD[1].replace('.', ':');
        BlockPos base = mc.player.blockPosition();
        if (FLAT) {
            command(mc, "fill " + at(base, -3, -3, -3) + " " + at(base, 4, -3, 7) + " minecraft:dirt");
            command(mc, "fill " + at(base, -3, -2, -3) + " " + at(base, 4, -2, 7) + " " + frame);
            command(mc, "fill " + at(base, 0, -2, 3) + " " + at(base, 1, -2, 4) + " " + portal);
        } else {
            command(mc, "fill " + at(base, -1, -2, 2) + " " + at(base, 2, 3, 2) + " " + frame);
            command(mc, "fill " + at(base, 0, -1, 2) + " " + at(base, 1, 2, 2) + " " + portal);
        }
        poolAt = base;
        log("built a portal of " + portal + " in a frame of " + frame);
    }

    private static BlockPos poolAt;

    private static String[] helperPortal() {
        if (!SCENARIO.startsWith("helper/")) {
            return null;
        }
        String[] parts = SCENARIO.split("/");
        return new String[] {"ipreforged.portal_helper", "minecraft.air", parts[1], parts[2]};
    }

    private static void useHelper(Minecraft mc) {
        if (ticks == 20 || ticks == 140) {
            command(mc, "item replace entity @s weapon.mainhand with minecraft:flint_and_steel");
        } else if (ticks == 60) {
            command(mc, "item replace entity @s weapon.mainhand with minecraft:air");
        } else if (ticks == 40) {
            clickHelper(mc);
        } else if (ticks == 59) {
            log(portalsNearby(mc) == 0 ? "helper: stays shut while no destination is chosen"
                : "FAILED: helper: opened without a destination");
        } else if (ticks == 80) {
            List<String> all = new ArrayList<>();
            String here = Convert.dimensionId(mc.level.dimension());
            mc.getSingleplayerServer().getAllLevels().forEach(level -> all.add(Convert.dimensionId(level.dimension())));
            all.remove(here);
            all.sort(Comparator.comparing((String id) -> !id.startsWith("minecraft:")).thenComparing(Comparator.naturalOrder()));
            int clicks = all.indexOf(MOD[3].replace('.', ':')) + 1;
            log("helper: " + clicks + " click(s) to choose " + MOD[3] + " out of " + all);
            for (int i = 0; i < clicks; i++) {
                clickHelper(mc);
            }
        } else if (ticks == 160) {
            clickHelper(mc);
        } else if (ticks == 400) {
            log(portalsNearby(mc) > 0 ? "helper: portal opened" : "FAILED: helper: no portal after lighting it");
        }
    }

    private static void clickHelper(Minecraft mc) {
        BlockPos block = poolAt.offset(0, -2, 2);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(block).add(0.0, 0.5, 0.0), Direction.UP, block, false));
    }

    private static final double SIDE_SPEED = 0.22;
    private static final int SIDE_SWEEP = 24;
    private static int sideStep;
    private static int sideRound;

    /** Sideways past the portal at three distances, sideways through it, and the same again on the other side. */
    private static void walkSideways(Minecraft mc) {
        fly(mc);
        if (lastLevel == null) {
            lastLevel = mc.level;
        }
        double up = mc.player.getDeltaMovement().y;
        if (sideRound < 3) {
            // Half a sweep out, a full one back, a full one out and half a sweep back: ends where it started.
            int at = sideStep++;
            int half = SIDE_SWEEP / 2;
            int way = at < half || at >= 3 * half && at < 5 * half || at >= 7 * half ? 1 : -1;
            if (at == 0) {
                mc.player.setYRot((direction > 0 ? 0.0F : 180.0F) + (sideRound == 2 ? 25.0F : 0.0F));
                mc.player.setXRot(0.0F);
                log("sideways: round " + sideRound + " in " + Convert.dimensionId(mc.level.dimension()) + " at " + mc.player.position());
            }
            if (at < 8 * half) {
                mc.player.setDeltaMovement(way * SIDE_SPEED, up, 0.0);
            } else if (at < 8 * half + 8) {
                mc.player.setDeltaMovement(0.0, up, sideRound == 2 ? 0.0 : -0.2 * direction);
            } else {
                sideStep = 0;
                sideRound++;
                sinceCrossing = 0;
            }
            return;
        }
        if (sinceCrossing == 0) {
            mc.player.setYRot(90.0F);
        }
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            crossings++;
            sinceCrossing = 1;
            flipPending = true;
            log("sideways: crossing " + crossings + " into " + Convert.dimensionId(mc.level.dimension()));
        }
        if (ClientAccess.screen(mc) != null) {
            screensDuringCrossing.add(ClientAccess.screen(mc).getClass().getSimpleName());
        }
        sinceCrossing++;
        if (flipPending && sinceCrossing > 8) {
            flipPending = false;
            direction = -direction;
            if (crossings == 3) {
                sideRound = 0;
                return;
            }
        }
        if (crossings >= 6 || sinceCrossing > 200) {
            log(crossings < 6 ? "FAILED: sideways: stuck after " + crossings + " crossings at " + mc.player.position()
                : screensDuringCrossing.isEmpty() ? "sideways done: 6 seamless crossings"
                : "FAILED: screens shown while crossing: " + screensDuringCrossing);
            stage = STOP;
            ticks = 0;
            return;
        }
        mc.player.setDeltaMovement(0.0, up, SIDE_SPEED * direction);
    }

    private static int cameraStep;
    private static double worstOffset;
    private static double worstBob;

    /** How far, in pixels, a point of the opening and the same point in the view behind it are apart on the screen. */
    public static void checkAligned(PortalSnapshot portal, Vec3D eye, Matrix4f mainView, Vec3D farEye, Matrix4f farView,
                                    Matrix4f projection) {
        if (!ENABLED) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Rect2D b = portal.shape().bounds();
        for (int i = 0; i < 4; i++) {
            Vec3D here = portal.frame().toWorld(i % 2 == 0 ? b.minU() : b.maxU(), i < 2 ? b.minV() : b.maxV(), 0.0);
            Vector4f a = onScreen(here.sub(eye), mainView, projection);
            Vector4f f = onScreen(portal.warp().applyPoint(here).sub(farEye), farView, projection);
            if (a.w > 0.5F && Math.abs(a.x) < a.w && Math.abs(a.y) < a.w) {
                worstOffset = Math.max(worstOffset, Math.hypot((a.x / a.w - f.x / f.w) * ClientAccess.mainTarget(mc).width / 2.0,
                    (a.y / a.w - f.y / f.w) * ClientAccess.mainTarget(mc).height / 2.0));
            }
        }
        worstBob = Math.max(worstBob, Math.hypot(mainView.m30(), mainView.m31()));
    }

    private static Vector4f onScreen(Vec3D offset, Matrix4f view, Matrix4f projection) {
        Vector4f p = view.transform(new Vector4f((float) offset.x(), (float) offset.y(), (float) offset.z(), 1.0F));
        return projection.transform(p);
    }

    private static void logAlignment(String when) {
        log(String.format(Locale.ROOT, "%s%s: the view is at most %.2f pixels off its opening (bobbing in the camera matrix %.3f)",
            worstOffset > 0.5 ? "FAILED: " : "", when, worstOffset, worstBob));
        worstOffset = 0.0;
        worstBob = 0.0;
    }

    private static void walkWithCamera(Minecraft mc) {
        int at = cameraStep++;
        if (at == 0) {
            lastLevel = mc.level;
            BlockPos base = mc.player.blockPosition();
            for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
                PortalSnapshot s = portal.snapshot();
                if (s != null && s.isInFront(Convert.vec(mc.player.getEyePosition()))) {
                    int floor = (int) Math.floor(s.bounds().minY() + 0.01) - 1 - base.getY();
                    command(mc, "fill " + at(base, -8, floor, -8) + " " + at(base, 9, floor, 1) + " stone");
                    BlockPos exit = BlockPos.containing(s.exitOrigin().x(), s.exitOrigin().y(), s.exitOrigin().z());
                    String in = "execute in " + s.targetDimension() + " run fill ";
                    command(mc, in + at(exit, -4, -2, 1) + " " + at(exit, 4, 4, 12) + " air");
                    command(mc, in + at(exit, -4, -3, 1) + " " + at(exit, 4, -3, 12) + " netherrack");
                    // Right behind the exit, where the camera would be if it did not stay on this side.
                    command(mc, in + at(exit, -4, -3, -6) + " " + at(exit, 4, 4, -1) + " netherrack");
                    break;
                }
            }
            mc.player.getAbilities().flying = false;
            mc.player.onUpdateAbilities();
        }
        double up = mc.player.getDeltaMovement().y;
        double x = 0.0;
        double z = 0.0;
        if (at < 40) {
            z = at < 20 ? -0.2 : 0.0;
        } else if (at < 160) {
            x = (at - 40) / 30 % 4 == 0 || (at - 40) / 30 % 4 == 3 ? 0.2 : -0.2;
            if (at == 41) {
                worstOffset = 0.0;
                worstBob = 0.0;
            }
        } else if (at == 160) {
            logAlignment("walking past the portal");
            shot(mc, "ipr-camera-0-walk.png");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(0.0F);
        } else if (at < 290) {
            z = 0.12;
            if (at % 4 == 0) {
                shot(mc, String.format(Locale.ROOT, "ipr-camera-1-back-%03d.png", at));
            }
        } else if (at == 290) {
            logAlignment("camera behind the player");
            log("camera: " + Convert.dimensionId(mc.level.dimension()) + " at " + mc.player.position());
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (at < 380) {
            z = -0.12;
            mc.player.setYRot(180.0F);
            if (at % 4 == 0) {
                shot(mc, String.format(Locale.ROOT, "ipr-camera-2-front-%03d.png", at));
            }
        } else {
            logAlignment("camera in front of the player");
            log("camera: " + Convert.dimensionId(mc.level.dimension()) + " at " + mc.player.position());
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            stage = STOP;
            ticks = 0;
            return;
        }
        mc.player.setDeltaMovement(x, up, z);
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            log("camera: step " + at + ", now in " + Convert.dimensionId(mc.level.dimension()));
        }
    }

    private static void stepIntoPool(Minecraft mc) {
        if (ticks == 1) {
            command(mc, "tp @s " + (poolAt.getX() + 1) + " " + poolAt.getY() + " " + (poolAt.getZ() + 4) + " 0 0");
        } else if (ticks > 1) {
            mc.player.getAbilities().flying = false;
            mc.player.onUpdateAbilities();
        }
    }

    private static PortalSnapshot farPortal;
    private static BlockPos farBlock;

    private static void changeFarSide(Minecraft mc) {
        for (PortalEntity portal : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
            PortalSnapshot s = portal.snapshot();
            if (s == null || !s.isInFront(Convert.vec(mc.player.getEyePosition()))) {
                continue;
            }
            Rect2D b = s.shape().bounds();
            Vec3D centre = s.warp().applyPoint(s.frame().toWorld((b.minU() + b.maxU()) / 2.0, (b.minV() + b.maxV()) / 2.0, 0.0));
            Vec3D at = centre.addScaled(s.warp().applyDirection(s.frame().normal()).negate(), 3.0);
            farPortal = s;
            farBlock = BlockPos.containing(at.x(), at.y(), at.z());
            command(mc, "execute in " + s.targetDimension() + " run setblock " + farBlock.getX() + " " + farBlock.getY() + " "
                + farBlock.getZ() + " minecraft:gold_block");
            log("placed a gold block on the far side at " + farBlock.toShortString());
            Vec3D behind = centre.addScaled(s.warp().applyDirection(s.frame().normal()), 1.0);
            BlockPos behindBlock = BlockPos.containing(behind.x(), behind.y(), behind.z());
            command(mc, "execute in " + s.targetDimension() + " run setblock " + behindBlock.getX() + " " + behindBlock.getY() + " "
                + behindBlock.getZ() + " minecraft:red_concrete");
            log("placed a red block right behind the far side's exit at " + behindBlock.toShortString() + " (must never show through the portal)");
            return;
        }
        log("FAILED: no portal in front to change the far side of");
    }

    private static void checkFarSide(Minecraft mc) {
        if (farPortal == null) {
            return;
        }
        RemoteLevelManager.RemoteWorld far = RemoteLevelManager.get(farPortal.targetDimension());
        if (far == null && Convert.dimensionId(mc.level.dimension()).equals(farPortal.targetDimension())) {
            log("far side check skipped: the player went through before it (moved by hand?)");
            return;
        }
        boolean seen = far != null && far.level().getBlockState(farBlock).is(Blocks.GOLD_BLOCK);
        log(seen ? "far side change reached the client (forwarded, chunk not resent)"
            : "FAILED: far side change did not reach the client's level of " + farPortal.targetDimension());
    }

    private static void resumeWorld(Minecraft mc) {
        String newest = newestTestWorld(mc);
        if (newest == null) {
            log("FAILED: no test world to resume (run the \"nether\" scenario first)");
            stage = STOP;
            ticks = 0;
            return;
        }
        log("resuming test world " + newest);
        //? if >=1.21 {
        mc.createWorldOpenFlows().openWorld(newest, () -> log("FAILED: opening " + newest + " was cancelled"));
        //?} else {
        /*mc.createWorldOpenFlows().loadLevel(ClientAccess.screen(mc), newest);
        *///?}
        next();
    }

    private static String newestTestWorld(Minecraft mc) {
        try (Stream<Path> dirs = Files.list(mc.getLevelSource().getBaseDir())) {
            return dirs.map(dir -> dir.getFileName().toString()).filter(name -> name.startsWith("ipr-devtest-"))
                .max(Comparator.naturalOrder()).orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private static int hubSpan() {
        try {
            return Integer.parseInt(System.getenv().getOrDefault("IPR_HUB_SPAN", "2400"));
        } catch (NumberFormatException e) {
            return 2400;
        }
    }

    private static void buildHub(Minecraft mc) {
        BlockPos base = mc.player.blockPosition();
        command(mc, "fill " + at(base, -6, -2, -5) + " " + at(base, 6, 5, 6) + " air");
        command(mc, "tp @s " + at(base, -2, 0, 0) + " 0 0");
        command(mc, "ipr make 3 4 minecraft:overworld 8 110 8 false false");
        command(mc, "tp @s " + at(base, 2, 0, 0) + " 0 0");
        command(mc, "ipr make 3 4 minecraft:overworld " + (8 + HUB_SPAN) + " 110 8 false false");
        command(mc, "tp @s " + at(base, 0, 0, -3) + " 0 20");
        log("hub: exits at x=8 and x=" + (8 + HUB_SPAN) + " in the Overworld");
    }

    private static String hubCheck() {
        if (lastViewStats.size() < 2) {
            return "hub: FAILED only " + lastViewStats.size() + " view(s) drawn: " + lastViewStats;
        }
        for (String stats : lastViewStats) {
            int at = stats.indexOf("C: ");
            int end = at < 0 ? -1 : stats.indexOf('/', at);
            if (end < 0) {
                return "hub: FAILED no section count in " + lastViewStats;
            }
            if (Integer.parseInt(stats.substring(at + 3, end).trim()) == 0) {
                return "hub: FAILED a view drew no terrain: " + lastViewStats;
            }
        }
        return "hub: every view drew terrain: " + lastViewStats;
    }

    public static void viewDrawn(Vec3D eye, String stats) {
        if (ENABLED) {
            VIEW_STATS.add(String.format(Locale.ROOT, "eye %.0f %.0f %.0f %s", eye.x(), eye.y(), eye.z(), stats));
        }
    }

    static List<String> lastViews() {
        return lastViewStats;
    }

    private static int portalsNearby(Minecraft mc) {
        return mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0)).size();
    }

    private static String portalLight(Minecraft mc) {
        PortalEntity gate = null;
        for (PortalEntity p : mc.level.getEntitiesOfClass(PortalEntity.class, mc.player.getBoundingBox().inflate(16.0))) {
            if (p.spec() != null && p.snapshot() != null && PortalFlags.has(p.spec().flags(), PortalFlags.FRAME_BOUND)
                && (gate == null || p.distanceToSqr(mc.player) < gate.distanceToSqr(mc.player))) {
                gate = p;
            }
        }
        if (gate == null) {
            return "FAILED: no lit frame nearby";
        }
        List<BlockPos> cells = NetherPortalHandler.openingCells(gate.snapshot());
        int lit = 0;
        int darkest = Integer.MAX_VALUE;
        for (BlockPos pos : cells) {
            if (mc.level.getBlockState(pos).is(ReforgedContent.portalLight())) {
                lit++;
            }
            darkest = Math.min(darkest, mc.level.getBrightness(LightLayer.BLOCK, pos));
        }
        String counts = lit + " of " + cells.size() + " cells of the opening hold the light, block light there at least " + darkest;
        if (lit == cells.size() && !cells.isEmpty() && darkest >= PortalLightBlock.GLOW) {
            return counts;
        }
        StringBuilder dark = new StringBuilder();
        var server = mc.getSingleplayerServer();
        var serverLevel = server == null ? null : server.getLevel(mc.level.dimension());
        for (BlockPos pos : cells) {
            int client = mc.level.getBrightness(LightLayer.BLOCK, pos);
            if (client < PortalLightBlock.GLOW) {
                dark.append(dark.length() == 0 ? "" : ", ").append(pos.toShortString()).append(": client ").append(client)
                    .append(", server ").append(serverLevel == null ? "?" : String.valueOf(serverLevel.getBrightness(LightLayer.BLOCK, pos)));
            }
        }
        return "FAILED: " + counts + (dark.length() == 0 ? "" : " (" + dark + ")");
    }

    private static Object workers() {
        //? if >=1.21.2 {
        /*return net.minecraft.util.Util.backgroundExecutor();
        *///?} else {
        return net.minecraft.Util.backgroundExecutor();
        //?}
    }

    /** Terrain and light come from the game's worker threads, which a slow computer keeps busy for a while. */
    private static void logFarSideWork(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (mobsDimension == null || server == null) {
            return;
        }
        int light = -1;
        int stale = 0;
        RemoteLevelManager.RemoteWorld far = RemoteLevelManager.get(mobsDimension);
        BlockPos centre = new BlockPos((int) Math.floor(mobsCentre.x()), (int) Math.floor(mobsCentre.y()),
            (int) Math.floor(mobsCentre.z()));
        for (var level : server.getAllLevels()) {
            if (Convert.dimensionId(level.dimension()).equals(mobsDimension)) {
                light = level.getBrightness(LightLayer.BLOCK, centre.offset(0, 0, -4));
                for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-4, -1, -4), centre.offset(4, 4, 8))) {
                    if (far != null && far.level().getBlockState(pos).getBlock() != level.getBlockState(pos).getBlock()) {
                        stale++;
                    }
                }
            }
        }
        log((stale > 0 ? "FAILED: " : "") + "far side after " + ticks + " ticks: " + stale + " outdated blocks, light at the exit on the server " + light + ", " + mc.getFps() + " fps, workers "
            + workers() + ", drawn " + lastViewStats);
        grab(mc, "ipr-devtest-5-after-" + ticks + ".png");
    }

    private static int gateLightsNearby(Minecraft mc) {
        BlockPos c = mc.player.blockPosition();
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-8, -8, -8), c.offset(8, 8, 8))) {
            if (mc.level.getBlockState(pos).is(ReforgedContent.portalLight())) {
                count++;
            }
        }
        return count;
    }

    private static void next() {
        stage++;
        ticks = 0;
    }

    private static void fly(Minecraft mc) {
        if (!mc.player.getAbilities().flying) {
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        }
    }

    private static void command(Minecraft mc, String command) {
        mc.player.connection.sendCommand(command);
    }

    private static String at(BlockPos origin, int dx, int dy, int dz) {
        return (origin.getX() + dx) + " " + (origin.getY() + dy) + " " + (origin.getZ() + dz);
    }

    public static void frameDrawn(Minecraft mc) {
        if (!VIEW_STATS.isEmpty()) {
            lastViewStats = List.copyOf(VIEW_STATS);
            VIEW_STATS.clear();
        }
        if (pendingShot != null) {
            String name = pendingShot;
            pendingShot = null;
            grab(mc, name);
        }
    }

    private static void shot(Minecraft mc, String name) {
        if (RendererCompat.drawsWithVulkan()) {
            pendingShot = name;
            return;
        }
        grab(mc, name);
    }

    private static void grab(Minecraft mc, String name) {
        //? if >=1.21.2 {
        /*Screenshot.grab(mc.gameDirectory, name, ClientAccess.mainTarget(mc), 1, message -> log("screenshot: " + message.getString()));
        *///?} else {
        Screenshot.grab(mc.gameDirectory, name, ClientAccess.mainTarget(mc), message -> log("screenshot: " + message.getString()));
        //?}
    }

    private static void log(String message) {
        Reforged.LOG.info("[devtest] {}", message);
    }
}
