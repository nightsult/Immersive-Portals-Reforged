package net.night.ipreforged;

import com.mojang.logging.LogUtils;
import net.night.ipreforged.impl.ApiAccess;
import net.night.ipreforged.impl.ApiImpl;
import net.night.ipreforged.platform.Platforms;
import net.night.nightlib.api.ModProfiler;
import net.night.nightlib.api.NightlibAPI;
import org.slf4j.Logger;

public final class Reforged {

    public static final String MOD_ID = "ipreforged";
    public static final String MOD_NAME = "Immersive Portals Reforged";
    public static final String SUPPORT_URL = "https://discord.com/invite/Uwv9cvFArS";
    public static final Logger LOG = LogUtils.getLogger();
    public static final ModProfiler PROFILER = NightlibAPI.getProfiler(MOD_ID);
    public static final boolean DIAGNOSTICS = !System.getProperty("ipreforged.devtest", "false").equals("false");

    private static boolean initialized;
    private static boolean clientInitialized;

    private Reforged() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        NightlibAPI.register(MOD_ID, SUPPORT_URL);
        ApiAccess.install(new ApiImpl());
        LOG.info("{} starting on {} (client={})", MOD_NAME, Platforms.get().loaderId(), Platforms.get().isClientDist());
    }

    public static void initClient() {
        if (clientInitialized) {
            return;
        }
        clientInitialized = true;
        //? if >=26.3 {
        /*net.night.ipreforged.client.view.PortalRenderer.registerPipelines();
        *///?}
        LOG.debug("{} client setup", MOD_NAME);
    }
}
