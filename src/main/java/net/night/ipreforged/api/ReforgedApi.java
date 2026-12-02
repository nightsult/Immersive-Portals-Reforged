package net.night.ipreforged.api;

import net.night.ipreforged.api.annotation.Stable;
import net.night.ipreforged.api.portal.PortalService;
import net.night.ipreforged.impl.ApiAccess;

@Stable
public interface ReforgedApi {

    int API_VERSION = 1;

    static ReforgedApi get() {
        return ApiAccess.instance();
    }

    int apiVersion();

    PortalService portals();
}
