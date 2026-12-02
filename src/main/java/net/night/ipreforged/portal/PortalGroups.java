package net.night.ipreforged.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.api.event.PortalEvents;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.content.ReforgedContent;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalGroupLayout;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.PortalSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PortalGroups {

    private PortalGroups() {
    }

    public static UUID spawn(MinecraftServer server, Map<GroupRole, PortalSnapshot> members, UUID owner) {
        PortalSnapshot primary = members.get(GroupRole.PRIMARY);
        if (primary == null) {
            throw new IllegalArgumentException("group without primary surface");
        }
        UUID group = primary.id();
        List<ServerLevel> levels = new ArrayList<>(members.size());
        for (PortalSnapshot m : members.values()) {
            ServerLevel level = server.getLevel(Ids.dimension(m.dimension()));
            if (level == null) {
                throw new IllegalArgumentException("unknown dimension " + m.dimension());
            }
            levels.add(level);
        }
        int i = 0;
        for (Map.Entry<GroupRole, PortalSnapshot> e : members.entrySet()) {
            ServerLevel level = levels.get(i++);
            PortalSnapshot snap = e.getValue();
            Vec3D o = snap.frame().origin();
            level.getChunk(BlockPos.containing(o.x(), o.y(), o.z()));
            Entity previous = level.getEntity(snap.id());
            if (previous != null) {
                previous.discard();
            }
            PortalEntity entity = new PortalEntity(ReforgedContent.portalType(), level);
            entity.setUUID(snap.id());
            entity.setSpec(PortalSpec.fromSnapshot(snap, group, e.getKey(), owner));
            if (!level.addFreshEntity(entity)) {
                Reforged.LOG.warn("Could not add portal {} to {}", snap.id(), snap.dimension());
            }
        }
        PortalEvents.CREATED.invoker().onCreated(levels.get(0), group, members);
        return group;
    }

    public static int remove(MinecraftServer server, UUID group, PortalEvents.RemovalCause cause) {
        int removed = 0;
        ServerLevel firstLevel = null;
        for (ServerLevel level : server.getAllLevels()) {
            for (GroupRole role : GroupRole.values()) {
                Entity e = level.getEntity(PortalGroupLayout.memberId(group, role));
                if (e instanceof PortalEntity) {
                    e.discard();
                    removed++;
                    if (firstLevel == null) {
                        firstLevel = level;
                    }
                }
            }
        }
        if (removed > 0) {
            PortalEvents.REMOVED.invoker().onRemoved(firstLevel, group, cause);
        }
        return removed;
    }
}
