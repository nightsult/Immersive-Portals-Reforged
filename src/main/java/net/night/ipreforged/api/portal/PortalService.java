package net.night.ipreforged.api.portal;

import net.minecraft.server.level.ServerLevel;
import net.night.ipreforged.api.annotation.Stable;

@Stable
public interface PortalService {

    PortalBuilder builder(ServerLevel level);
}
