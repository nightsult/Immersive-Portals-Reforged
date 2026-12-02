package net.night.ipreforged.core.plan;

import net.night.ipreforged.core.math.Box3D;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.Collection;

@FunctionalInterface
public interface PortalSource {

    Collection<PortalSnapshot> portalsIn(String dimension, Box3D area);
}
