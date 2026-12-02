package net.night.ipreforged.api.event;

import net.minecraft.server.level.ServerLevel;
import net.night.ipreforged.api.annotation.Stable;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.Map;
import java.util.UUID;

@Stable
public final class PortalEvents {

    private PortalEvents() {
    }

    public enum RemovalCause { COMMAND, API, FRAME_BROKEN, DIMENSION_REMOVED, INVALID }

    @FunctionalInterface
    public interface Created {
        void onCreated(ServerLevel level, UUID group, Map<GroupRole, PortalSnapshot> members);
    }

    @FunctionalInterface
    public interface Removed {
        void onRemoved(ServerLevel level, UUID group, RemovalCause cause);
    }

    public static final ApiEvent<Created> CREATED = ApiEvent.create(Created.class, listeners -> (level, group, members) -> {
        for (Created l : listeners) {
            l.onCreated(level, group, members);
        }
    });

    public static final ApiEvent<Removed> REMOVED = ApiEvent.create(Removed.class, listeners -> (level, group, cause) -> {
        for (Removed l : listeners) {
            l.onRemoved(level, group, cause);
        }
    });
}
