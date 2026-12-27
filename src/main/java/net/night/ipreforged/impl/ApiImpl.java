package net.night.ipreforged.impl;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.api.ReforgedApi;
import net.night.ipreforged.api.portal.PortalBuilder;
import net.night.ipreforged.api.portal.PortalService;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalGroupLayout;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalGroups;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class ApiImpl implements ReforgedApi, PortalService {

    @Override
    public String version() {
        return BuildVersion.VERSION;
    }

    @Override
    @Deprecated
    public int apiVersion() {
        return API_VERSION;
    }

    @Override
    public PortalService portals() {
        return this;
    }

    @Override
    public PortalBuilder builder(ServerLevel level) {
        return new Builder(Objects.requireNonNull(level, "level"));
    }

    static Frame3D frameFacing(Vec3D origin, Direction facing) {
        Vec3D n = new Vec3D(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3D v = switch (facing) {
            case UP -> Vec3D.UNIT_Z.negate();
            case DOWN -> Vec3D.UNIT_Z;
            default -> Vec3D.UNIT_Y;
        };
        Vec3D u = v.cross(n);
        return new Frame3D(origin, u, v);
    }

    private static final class Builder implements PortalBuilder {
        private final ServerLevel level;
        private Vec3D origin;
        private Direction facing = Direction.SOUTH;
        private Quat orientation;
        private Shape2D shape = RectShape.centered(1, 2);
        private ResourceKey<Level> destinationLevel;
        private Vec3D exit;
        private Quat rotation = Quat.IDENTITY;
        private double scale = 1.0;
        private int flags = PortalFlags.DEFAULTS;
        private boolean twoWay;
        private boolean twoSided;
        private UUID groupId;

        Builder(ServerLevel level) {
            this.level = level;
        }

        @Override
        public PortalBuilder origin(Vec3 origin) {
            this.origin = Convert.vec(origin);
            return this;
        }

        @Override
        public PortalBuilder facing(Direction facing) {
            this.facing = Objects.requireNonNull(facing);
            this.orientation = null;
            return this;
        }

        @Override
        public PortalBuilder orientation(Quat orientation) {
            this.orientation = orientation.normalized();
            return this;
        }

        @Override
        public PortalBuilder size(double width, double height) {
            if (!(width > 0) || !(height > 0)) {
                throw new IllegalArgumentException("size must be positive");
            }
            this.shape = RectShape.centered(width, height);
            return this;
        }

        @Override
        public PortalBuilder shape(Shape2D shape) {
            this.shape = Objects.requireNonNull(shape);
            return this;
        }

        @Override
        public PortalBuilder destination(ResourceKey<Level> level, Vec3 exitOrigin) {
            this.destinationLevel = Objects.requireNonNull(level);
            this.exit = Convert.vec(exitOrigin);
            return this;
        }

        @Override
        public PortalBuilder rotation(Quat rotation) {
            this.rotation = rotation.normalized();
            return this;
        }

        @Override
        public PortalBuilder scale(double scale) {
            if (!(scale > 0) || !Double.isFinite(scale)) {
                throw new IllegalArgumentException("scale must be finite and > 0");
            }
            this.scale = scale;
            return this;
        }

        @Override
        public PortalBuilder flags(int flags) {
            this.flags = flags;
            return this;
        }

        @Override
        public PortalBuilder twoWay() {
            this.twoWay = true;
            return this;
        }

        @Override
        public PortalBuilder twoSided() {
            this.twoSided = true;
            return this;
        }

        @Override
        public PortalBuilder groupId(UUID groupId) {
            this.groupId = Objects.requireNonNull(groupId);
            return this;
        }

        @Override
        public Map<GroupRole, PortalSnapshot> preview() {
            if (origin == null || destinationLevel == null) {
                throw new IllegalStateException("origin and destination are required");
            }
            UUID id = groupId != null ? groupId : UUID.randomUUID();
            Frame3D frame = orientation != null ? Frame3D.fromOrientation(origin, orientation) : frameFacing(origin, facing);
            PortalSnapshot primary = PortalSnapshot.create(id, Convert.dimensionId(level.dimension()), frame, shape,
                Convert.dimensionId(destinationLevel), exit, rotation, scale, flags);
            return PortalGroupLayout.layout(primary, twoWay, twoSided);
        }

        @Override
        public UUID build() {
            return PortalGroups.spawn(level.getServer(), preview(), null);
        }
    }
}
