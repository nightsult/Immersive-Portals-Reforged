package net.night.ipreforged.api.event;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.annotation.Stable;
import net.night.ipreforged.core.portal.PortalSnapshot;

@Stable
public final class TeleportEvents {

    private TeleportEvents() {
    }

    public static final class Pending {
        private final Entity entity;
        private final PortalSnapshot portal;
        private final ResourceKey<Level> destinationLevel;
        private final Vec3 destination;
        private boolean cancelled;

        public Pending(Entity entity, PortalSnapshot portal, ResourceKey<Level> destinationLevel, Vec3 destination) {
            this.entity = entity;
            this.portal = portal;
            this.destinationLevel = destinationLevel;
            this.destination = destination;
        }

        public Entity entity() {
            return entity;
        }

        public PortalSnapshot portal() {
            return portal;
        }

        public ResourceKey<Level> destinationLevel() {
            return destinationLevel;
        }

        public Vec3 destination() {
            return destination;
        }

        public void cancel() {
            cancelled = true;
        }

        public boolean isCancelled() {
            return cancelled;
        }
    }

    @FunctionalInterface
    public interface Before {
        void onBeforeTeleport(Pending pending);
    }

    @FunctionalInterface
    public interface After {
        void onAfterTeleport(Entity entity, PortalSnapshot portal, ResourceKey<Level> from, ResourceKey<Level> to);
    }

    public static final ApiEvent<Before> BEFORE = ApiEvent.create(Before.class, listeners -> pending -> {
        for (Before l : listeners) {
            l.onBeforeTeleport(pending);
            if (pending.isCancelled()) {
                return;
            }
        }
    });

    public static final ApiEvent<After> AFTER = ApiEvent.create(After.class, listeners -> (entity, portal, from, to) -> {
        for (After l : listeners) {
            l.onAfterTeleport(entity, portal, from, to);
        }
    });
}
