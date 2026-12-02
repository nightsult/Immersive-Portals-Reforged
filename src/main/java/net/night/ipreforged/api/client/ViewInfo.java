package net.night.ipreforged.api.client;

import net.night.ipreforged.api.annotation.Stable;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalSnapshot;

@Stable
public record ViewInfo(int depth, PortalSnapshot portal, String dimension, Vec3D eye, boolean reduced) {
}
