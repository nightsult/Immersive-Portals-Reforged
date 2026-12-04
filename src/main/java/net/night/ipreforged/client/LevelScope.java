package net.night.ipreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.LevelRenderer;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.mixin.client.ClientPacketListenerAccessor;
import net.night.ipreforged.mixin.client.MinecraftAccessor;
//? if >=26.3 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
*///?}

public final class LevelScope implements AutoCloseable {

    private static int depth;
    private static boolean warnedForeignChange;
    private static LevelScope current;

    private final Minecraft mc;
    private final ClientLevel level;
    private final LevelRenderer renderer;
    private final ClientLevel previousLevel;
    private final LevelRenderer previousRenderer;
    //? if >=26.3 {
    /*private final LevelExtractor extractor;
    private final LevelExtractor previousExtractor;
    *///?}
    private final ClientLevel previousListenerLevel;
    private final ClientPacketListener listener;
    private final int myDepth;
    private final boolean remote;
    private final LevelScope outer;
    private boolean closed;

    //? if >=26.3 {
    /*private LevelScope(Minecraft mc, ClientLevel level, LevelRenderer renderer, LevelExtractor extractor, boolean remote) {
    *///?} else {
    private LevelScope(Minecraft mc, ClientLevel level, LevelRenderer renderer, boolean remote) {
    //?}
        this.mc = mc;
        this.remote = remote;
        this.outer = current;
        this.level = level;
        this.renderer = renderer;
        this.previousLevel = mc.level;
        this.previousRenderer = mc.levelRenderer;
        //? if >=26.3 {
        /*this.extractor = extractor;
        this.previousExtractor = mc.levelExtractor;
        *///?}
        this.listener = mc.getConnection();
        this.previousListenerLevel = listener != null ? ((ClientPacketListenerAccessor) listener).ipreforged$getLevel() : null;
        mc.level = level;
        ((MinecraftAccessor) mc).ipreforged$setLevelRenderer(renderer);
        //? if >=26.3 {
        /*((MinecraftAccessor) mc).ipreforged$setLevelExtractor(extractor);
        *///?}
        if (listener != null) {
            ((ClientPacketListenerAccessor) listener).ipreforged$setLevel(level);
        }
        this.myDepth = ++depth;
        current = this;
    }

    //? if >=26.3 {
    /*public static LevelScope enter(ClientLevel level, LevelRenderer renderer, LevelExtractor extractor) {
        return new LevelScope(Minecraft.getInstance(), level, renderer, extractor, true);
    }
    *///?} else {
    public static LevelScope enter(ClientLevel level, LevelRenderer renderer) {
        return new LevelScope(Minecraft.getInstance(), level, renderer, true);
    }
    //?}

    public static LevelScope enterMain(Minecraft mc) {
        //? if >=26.3 {
        /*return new LevelScope(mc, mc.level, mc.levelRenderer, mc.levelExtractor, false);
        *///?} else {
        return new LevelScope(mc, mc.level, mc.levelRenderer, false);
        //?}
    }

    public static boolean active() {
        return depth > 0;
    }

    public static boolean remote() {
        return current != null && current.remote;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (myDepth != depth) {
            throw new IllegalStateException("LevelScope closed out of order (" + myDepth + " vs " + depth + ")");
        }
        depth--;
        current = outer;
        boolean foreign = false;
        if (mc.level == level) {
            mc.level = previousLevel;
        } else {
            foreign = true;
        }
        if (mc.levelRenderer == renderer) {
            ((MinecraftAccessor) mc).ipreforged$setLevelRenderer(previousRenderer);
        } else {
            foreign = true;
        }
        //? if >=26.3 {
        /*if (mc.levelExtractor == extractor) {
            ((MinecraftAccessor) mc).ipreforged$setLevelExtractor(previousExtractor);
        } else {
            foreign = true;
        }
        *///?}
        if (listener != null) {
            ClientPacketListenerAccessor acc = (ClientPacketListenerAccessor) listener;
            if (acc.ipreforged$getLevel() == level) {
                acc.ipreforged$setLevel(previousListenerLevel);
            } else {
                foreign = true;
            }
        }
        if (foreign && !warnedForeignChange) {
            warnedForeignChange = true;
            Reforged.LOG.warn("The client level changed while a portal level scope was open; keeping the new level",
                new IllegalStateException("diagnostic stack trace"));
        }
    }
}
