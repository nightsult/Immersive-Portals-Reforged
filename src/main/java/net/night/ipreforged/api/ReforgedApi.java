package net.night.ipreforged.api;

import net.night.ipreforged.api.annotation.Stable;
import net.night.ipreforged.api.portal.PortalService;
import net.night.ipreforged.core.ModVersion;
import net.night.ipreforged.impl.ApiAccess;
import net.night.ipreforged.impl.BuildVersion;

@Stable
public interface ReforgedApi {

    /**
     * The version of the mod your code was compiled against, such as {@code 0.3.0-alpha.1}. The API has no number of
     * its own: it is versioned with the mod.
     */
    String VERSION = BuildVersion.VERSION;

    /** @deprecated stays at 1; use {@link #VERSION}. */
    @Deprecated
    int API_VERSION = 1;

    static ReforgedApi get() {
        return ApiAccess.instance();
    }

    /** The version of the mod installed in the game. */
    String version();

    /** Whether the installed mod is {@code version} or newer. A pre-release comes before its release. */
    default boolean isAtLeast(String version) {
        return ModVersion.compare(version(), version) >= 0;
    }

    /** @deprecated stays at 1; use {@link #version()} or {@link #isAtLeast(String)}. */
    @Deprecated
    int apiVersion();

    PortalService portals();
}
