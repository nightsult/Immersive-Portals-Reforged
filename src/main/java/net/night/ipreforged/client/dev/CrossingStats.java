package net.night.ipreforged.client.dev;

import net.minecraft.client.Minecraft;
import net.night.ipreforged.Reforged;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

public final class CrossingStats {

    private static final long SLOW_FRAME_MIN_MS = 25;
    private static final double SLOW_FACTOR = 2.5;
    private static final long BEFORE_MS = 1500;
    private static final long AFTER_MS = 3000;
    private static final int HISTORY = 256;

    private static final long[] ENDS = new long[HISTORY];
    private static final long[] LENGTHS = new long[HISTORY];
    private static final long[] VIEWS = new long[HISTORY];
    private static final long[] GCS = new long[HISTORY];
    private static int head;
    private static int count;

    private static long lastFrame;
    private static long lastGcMillis = -1;
    private static long viewsThisFrame;

    private static long travelAt;
    private static boolean firstFrameAfterTravel;
    private static long until;
    private static long worstFrame;
    private static int frames;
    private static int slowFrames;
    private static int remotePackets;
    private static int serverMoves;
    private static long switchNanos;
    private static double usualNanos;

    private CrossingStats() {
    }

    public static void travelled(long nanos) {
        if (!Reforged.DIAGNOSTICS) {
            return;
        }
        long now = System.nanoTime();
        travelAt = now;
        firstFrameAfterTravel = true;
        until = now + AFTER_MS * 1_000_000L;
        worstFrame = 0;
        frames = 0;
        slowFrames = 0;
        remotePackets = 0;
        serverMoves = 0;
        switchNanos = nanos;
        for (int i = 0; i < count; i++) {
            int k = Math.floorMod(head - count + i, HISTORY);
            if (now - ENDS[k] <= BEFORE_MS * 1_000_000L && LENGTHS[k] > slowNanos()) {
                logSlow(ENDS[k], LENGTHS[k], VIEWS[k], GCS[k]);
            }
        }
    }

    public static void viewsTook(long nanos) {
        viewsThisFrame += nanos;
    }

    public static void frame() {
        if (!Reforged.DIAGNOSTICS) {
            return;
        }
        long now = System.nanoTime();
        if (firstFrameAfterTravel) {
            firstFrameAfterTravel = false;
            DevSmokeTest.firstFrameAfterTravel(Minecraft.getInstance());
        }
        long gcMillis = gcMillis();
        if (lastFrame != 0) {
            long length = now - lastFrame;
            long gc = lastGcMillis < 0 ? 0 : gcMillis - lastGcMillis;
            usualNanos = usualNanos == 0.0 ? length : usualNanos + (Math.min(length, 4.0 * usualNanos) - usualNanos) * 0.05;
            ENDS[head] = now;
            LENGTHS[head] = length;
            VIEWS[head] = viewsThisFrame;
            GCS[head] = gc;
            head = (head + 1) % HISTORY;
            count = Math.min(count + 1, HISTORY);
            if (until != 0) {
                frames++;
                worstFrame = Math.max(worstFrame, length);
                if (length > slowNanos()) {
                    slowFrames++;
                    logSlow(now, length, viewsThisFrame, gc);
                }
                if (now >= until) {
                    until = 0;
                    Reforged.LOG.info("After the travel: switch {} ms; {} frames in {} s, longest {} ms, {} slow (over {} ms, or {}x the usual "
                            + "frame when longer); {} remote chunk packets; {} position corrections",
                        switchNanos / 1_000_000L, frames, AFTER_MS / 1000, worstFrame / 1_000_000L, slowFrames, SLOW_FRAME_MIN_MS, SLOW_FACTOR,
                        remotePackets, serverMoves);
                }
            }
        }
        lastFrame = now;
        lastGcMillis = gcMillis;
        viewsThisFrame = 0;
    }

    public static void serverMovedPlayer() {
        if (Reforged.DIAGNOSTICS && travelAt != 0 && System.nanoTime() - travelAt < AFTER_MS * 1_000_000L) {
            serverMoves++;
            Reforged.LOG.info("The server moved the player {} ms after the switch", (System.nanoTime() - travelAt) / 1_000_000L);
        }
    }

    public static void remotePacket() {
        if (until != 0) {
            remotePackets++;
        }
    }

    private static void logSlow(long end, long length, long views, long gcMillis) {
        long start = end - length;
        Reforged.LOG.info("Slow frame around a crossing: {} ms, starting {} ms {} the switch; views {} ms, GC {} ms",
            length / 1_000_000L, Math.abs(start - travelAt) / 1_000_000L, start < travelAt ? "before" : "after",
            views / 1_000_000L, gcMillis);
    }

    private static long slowNanos() {
        return (long) Math.max(SLOW_FRAME_MIN_MS * 1_000_000.0, SLOW_FACTOR * usualNanos);
    }

    private static long gcMillis() {
        long total = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            long t = gc.getCollectionTime();
            if (t > 0) {
                total += t;
            }
        }
        return total;
    }
}
