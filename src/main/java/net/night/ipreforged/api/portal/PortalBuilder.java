package net.night.ipreforged.api.portal;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.annotation.Experimental;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;

import java.util.Map;
import java.util.UUID;

@Experimental
public interface PortalBuilder {

    PortalBuilder origin(Vec3 origin);

    PortalBuilder facing(Direction facing);

    PortalBuilder orientation(Quat orientation);

    PortalBuilder size(double width, double height);

    PortalBuilder shape(Shape2D shape);

    PortalBuilder destination(ResourceKey<Level> level, Vec3 exitOrigin);

    PortalBuilder rotation(Quat rotation);

    PortalBuilder scale(double scale);

    PortalBuilder flags(int flags);

    PortalBuilder twoWay();

    PortalBuilder twoSided();

    PortalBuilder groupId(UUID groupId);

    Map<GroupRole, PortalSnapshot> preview();

    UUID build();
}
