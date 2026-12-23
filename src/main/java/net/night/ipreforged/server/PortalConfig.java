package net.night.ipreforged.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.platform.Platforms;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** config/ipreforged.json, read again every time a server starts. */
public final class PortalConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Turns the portals of other mods into see-through ones. */
    public boolean modPortals = true;
    /** Lets the Portal Helper block open portals. */
    public boolean portalHelper = true;
    /** Dimensions the Portal Helper does not offer. */
    public List<String> helperBlockedDimensions = new ArrayList<>();
    /** Portal blocks of other mods to leave as they are. */
    public List<String> ignoredPortalBlocks = new ArrayList<>(List.of("divinerpg:arcana_portal", "divinerpg:vethea_portal"));
    /** Portal blocks whose destination cannot be found out by itself. */
    public List<Entry> extraPortalBlocks = new ArrayList<>();

    public static final class Entry {
        public String block;
        public String dimension;
        public String home = "minecraft:overworld";
    }

    private static PortalConfig current;

    private PortalConfig() {
    }

    public static synchronized PortalConfig get() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    static synchronized void forget() {
        current = null;
    }

    private static PortalConfig load() {
        Path file = Platforms.get().configDir().resolve(Reforged.MOD_ID + ".json");
        PortalConfig config = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                config = GSON.fromJson(reader, PortalConfig.class);
            } catch (IOException | RuntimeException e) {
                Reforged.LOG.warn("Could not read {}; using the defaults", file, e);
                return new PortalConfig();
            }
        }
        if (config != null) {
            config.fillGaps();
            return config;
        }
        config = new PortalConfig();
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            Reforged.LOG.warn("Could not write {}", file, e);
        }
        return config;
    }

    private void fillGaps() {
        helperBlockedDimensions = helperBlockedDimensions == null ? new ArrayList<>() : helperBlockedDimensions;
        ignoredPortalBlocks = ignoredPortalBlocks == null ? new ArrayList<>() : ignoredPortalBlocks;
        extraPortalBlocks = extraPortalBlocks == null ? new ArrayList<>() : extraPortalBlocks;
        extraPortalBlocks.removeIf(e -> e == null || e.block == null || e.dimension == null);
        extraPortalBlocks.forEach(e -> e.home = e.home == null ? "minecraft:overworld" : e.home);
    }
}
