package net.night.ipreforged.core.portal;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public final class PortalGroupLayout {

    private PortalGroupLayout() {
    }

    public static UUID memberId(UUID groupId, GroupRole role) {
        if (role == GroupRole.PRIMARY) {
            return groupId;
        }
        String key = groupId + "/" + role.name();
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    public static Map<GroupRole, PortalSnapshot> layout(PortalSnapshot primary, boolean twoWay, boolean twoSided) {
        UUID group = primary.id();
        EnumMap<GroupRole, PortalSnapshot> out = new EnumMap<>(GroupRole.class);
        out.put(GroupRole.PRIMARY, primary);
        if (twoSided) {
            out.put(GroupRole.BACKFACE, primary.flipped(memberId(group, GroupRole.BACKFACE)));
        }
        if (twoWay) {
            if (primary.hasFlag(PortalFlags.MIRROR)) {
                throw new IllegalArgumentException("mirrors cannot be two-way");
            }
            PortalSnapshot reverse = primary.reverse(memberId(group, GroupRole.REVERSE));
            out.put(GroupRole.REVERSE, reverse);
            if (twoSided) {
                out.put(GroupRole.REVERSE_BACKFACE, reverse.flipped(memberId(group, GroupRole.REVERSE_BACKFACE)));
            }
        }
        return Collections.unmodifiableMap(out);
    }
}
