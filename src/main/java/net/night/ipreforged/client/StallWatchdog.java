package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.night.ipreforged.bridge.ClientAccess;
import net.night.ipreforged.Reforged;

import java.util.Map;
import java.util.concurrent.TimeUnit;
//? if =1.20.1 {
/*import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
*///?} elif =1.21.1 {
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
//?} else {
/*import net.minecraft.client.gui.screens.GenericMessageScreen;
*///?}

public final class StallWatchdog {

    private static final boolean DEVTEST = !"false".equals(System.getProperty("ipreforged.devtest", "false"));
    private static final boolean DEV_RUN = DEVTEST || Boolean.getBoolean("ipreforged.devrun");
    private static final long DEV_EXIT_GRACE_MILLIS = 5000L;
    private static final long STALL_SECONDS = DEVTEST ? 2 : 8;
    private static final long POLL_MILLIS = DEVTEST ? 250L : 2000L;
    private static final long BUSY_STALL_SECONDS = 60;
    private static final long STALL_NANOS = TimeUnit.SECONDS.toNanos(STALL_SECONDS);
    private static final long BUSY_STALL_NANOS = TimeUnit.SECONDS.toNanos(BUSY_STALL_SECONDS);

    private static volatile long lastBeat = System.nanoTime();
    private static volatile Thread clientThread;

    private StallWatchdog() {
    }

    public static void onClientTick() {
        if (clientThread == null) {
            start();
        }
        lastBeat = System.nanoTime();
    }

    private static synchronized void start() {
        if (clientThread != null) {
            return;
        }
        clientThread = Thread.currentThread();
        Thread watcher = new Thread(StallWatchdog::watch, "ipreforged stall watchdog");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void watch() {
        boolean reported = false;
        while (true) {
            try {
                Thread.sleep(POLL_MILLIS);
            } catch (InterruptedException e) {
                return;
            }
            if (!clientThread.isAlive()) {
                if (DEV_RUN) {
                    endDevelopmentRun();
                }
                return;
            }
            long idle = System.nanoTime() - lastBeat;
            if (idle < STALL_NANOS) {
                reported = false;
            } else if (!reported) {
                boolean busy = busy();
                if (idle >= (busy ? BUSY_STALL_NANOS : STALL_NANOS)) {
                    reported = true;
                    report(TimeUnit.NANOSECONDS.toSeconds(idle), busy);
                }
            }
        }
    }

    private static boolean busy() {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = ClientAccess.screen(mc);
        return mc.level == null || screen instanceof ProgressScreen || screen instanceof LevelLoadingScreen
            || screen instanceof ConnectScreen
            //? if =1.20.1 {
            /*|| screen instanceof GenericDirtMessageScreen || screen instanceof ReceivingLevelScreen
            *///?} elif =1.21.1 {
            || screen instanceof GenericMessageScreen || screen instanceof ReceivingLevelScreen
            //?} else {
            /*|| screen instanceof GenericMessageScreen
            *///?}
            ;
    }

    private static void report(long seconds, boolean busy) {
        StringBuilder text = new StringBuilder("The client thread has not ticked for ")
            .append(seconds).append(" s").append(busy ? " (while loading, saving or connecting)" : "")
            .append(". Where things are:");
        for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
            Thread t = e.getKey();
            StackTraceElement[] stack = e.getValue();
            boolean main = t == clientThread || t.getName().equals("Server thread");
            if (!main && (stack.length == 0 || idlePoolThread(stack))) {
                continue;
            }
            text.append("\n  \"").append(t.getName()).append("\" ").append(t.getState());
            for (int i = 0; i < stack.length && i < 40; i++) {
                text.append("\n      at ").append(stack[i]);
            }
        }
        Reforged.LOG.warn(text.toString());
    }

    private static void endDevelopmentRun() {
        try {
            Thread.sleep(DEV_EXIT_GRACE_MILLIS);
        } catch (InterruptedException e) {
            return;
        }
        StringBuilder keptAlive = new StringBuilder();
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (!t.isDaemon() && t != Thread.currentThread() && !"DestroyJavaVM".equals(t.getName())) {
                keptAlive.append(keptAlive.length() == 0 ? "" : ", ").append(t.getName());
            }
        }
        System.err.println("[ipreforged] The game has closed; ending this development run, which these"
            + " non-daemon threads kept alive: " + keptAlive);
        Runtime.getRuntime().halt(0);
    }

    private static boolean idlePoolThread(StackTraceElement[] stack) {
        for (StackTraceElement frame : stack) {
            String method = frame.getClassName() + "." + frame.getMethodName();
            if (method.contains("ForkJoinPool.awaitWork") || method.contains("ThreadPoolExecutor.getTask")
                || method.contains("ScheduledThreadPoolExecutor$DelayedWorkQueue.take")) {
                return true;
            }
        }
        return false;
    }
}
