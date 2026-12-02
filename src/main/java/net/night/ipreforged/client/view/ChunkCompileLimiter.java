package net.night.ipreforged.client.view;

import net.night.ipreforged.api.client.RenderViews;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class ChunkCompileLimiter {

    static final int TARGET_BYTES = 768 * 1024;
    static final int MAX_SECTIONS = 24;
    private static final long SETTLING_NANOS = 3_000_000_000L;
    private static final int LEARN_EVERY = 64;

    private static final AtomicLong STAGED = new AtomicLong();
    private static double bytesPerSection = 48 * 1024;
    private static long learnedStaged;
    private static int learnedSections;
    private static long settlingUntil;
    private static long heldBack;

    private ChunkCompileLimiter() {
    }

    public static void crossed() {
        settlingUntil = System.nanoTime() + SETTLING_NANOS;
    }

    public static void staged(long bytes) {
        STAGED.addAndGet(bytes);
    }

    public static int budget() {
        if (!RenderViews.isRenderingPortalView()) {
            if (settlingUntil == 0L) {
                return Integer.MAX_VALUE;
            }
            if (System.nanoTime() >= settlingUntil) {
                settlingUntil = 0L;
                return Integer.MAX_VALUE;
            }
        }
        return (int) Math.max(1.0, Math.min(MAX_SECTIONS, TARGET_BYTES / bytesPerSection));
    }

    public static <T> void choose(List<T> waiting, ToDoubleFunction<T> distanceSquared, Predicate<T> changedByPlayer) {
        int budget = budget();
        if (waiting.size() > budget) {
            waiting.sort(Comparator.comparing((T s) -> !changedByPlayer.test(s)).thenComparingDouble(distanceSquared));
            int keep = budget;
            while (keep < waiting.size() && changedByPlayer.test(waiting.get(keep))) {
                keep++;
            }
            heldBack += waiting.size() - keep;
            waiting.subList(keep, waiting.size()).clear();
        }
        learn(waiting.size());
    }

    private static void learn(int started) {
        learnedSections += started;
        if (learnedSections < LEARN_EVERY) {
            return;
        }
        long staged = STAGED.get();
        double measured = (staged - learnedStaged) / (double) learnedSections;
        if (measured > 0.0) {
            bytesPerSection = Math.max(4 * 1024, Math.min(1024 * 1024, 0.5 * bytesPerSection + 0.5 * measured));
        }
        learnedStaged = staged;
        learnedSections = 0;
    }

    public static long heldBack() {
        return heldBack;
    }

    public static double bytesPerSection() {
        return bytesPerSection;
    }
}
