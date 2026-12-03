package net.night.ipreforged.compat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.night.ipreforged.Reforged;

import java.lang.reflect.Method;

public final class RendererCompat {

    private static final boolean VULKAN = present("net.vulkanmod.Initializer");
    private static final String VULKAN_NOTICE = "[Immersive Portals Reforged] VulkanMod is installed: portals still take you"
        + " across, but you can't see through them. Their openings show a Nether portal surface instead.";
    private static boolean announced;
    private static boolean noticeShown;
    private static boolean chunkMapFailed;

    private RendererCompat() {
    }

    public static void tickClient(Minecraft mc) {
        if (!VULKAN) {
            return;
        }
        if (mc.level == null) {
            noticeShown = false;
        } else if (!noticeShown && mc.player != null) {
            noticeShown = true;
            mc.player.sendSystemMessage(Component.literal(VULKAN_NOTICE).withStyle(ChatFormatting.YELLOW));
        }
    }

    public static boolean sharedTerrainRenderer() {
        return VULKAN;
    }

    public static boolean drawsWithVulkan() {
        return VULKAN;
    }

    public static boolean viewsOff() {
        if (!VULKAN) {
            return false;
        }
        if (!announced) {
            announced = true;
            Reforged.LOG.info("VulkanMod draws the game: portal views are off, crossing still works");
        }
        return true;
    }

    public static void markChunksReady(Level level, int centerX, int centerZ, int radius) {
        if (!VULKAN || chunkMapFailed) {
            return;
        }
        try {
            Class<?> type = Class.forName("net.vulkanmod.render.chunk.ChunkStatusMap", false, RendererCompat.class.getClassLoader());
            Object map = type.getField("INSTANCE").get(null);
            if (map == null) {
                return;
            }
            byte ready = type.getField("CHUNK_READY").getByte(null);
            Method set = type.getMethod("setChunkStatus", int.class, int.class, byte.class);
            Method neighbours = type.getMethod("updateNeighbours", int.class, int.class);
            for (int x = centerX - radius; x <= centerX + radius; x++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    if (level.hasChunk(x, z)) {
                        set.invoke(map, x, z, ready);
                    }
                }
            }
            for (int x = centerX - radius; x <= centerX + radius; x++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    if (level.hasChunk(x, z)) {
                        neighbours.invoke(map, x, z);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            chunkMapFailed = true;
            Reforged.LOG.warn("Could not mark the chunks of the new dimension as loaded for VulkanMod", e);
        }
    }

    private static boolean present(String className) {
        try {
            Class.forName(className, false, RendererCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
