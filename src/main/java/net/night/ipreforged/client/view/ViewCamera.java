package net.night.ipreforged.client.view;

//? if <1.21.2 {
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

final class ViewCamera extends Camera {

    static ViewCamera pinnedAt(Camera source) {
        ViewCamera pinned = new ViewCamera();
        pinned.setPosition(source.getPosition());
        return pinned;
    }

    void place(BlockGetter level, Entity entity, double x, double y, double z, float yaw, float pitch, float partialTick) {
        setup(level, entity, true, false, partialTick);
        setRotation(yaw, pitch);
        setPosition(x, y, z);
    }
}
//?} else {
/*import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

import java.util.UUID;

final class ViewCamera extends Camera {

    private final Quaternionf orientation = new Quaternionf();
    private final Matrix4f viewRotation = new Matrix4f();
    private Frustum frustum = new Frustum(new Matrix4f(), new Matrix4f());
    private ClientLevel placedIn;
    private UUID placedFor;

    static ViewCamera pinnedAt(Camera source) {
        ViewCamera pinned = new ViewCamera();
        pinned.setPosition(source.position());
        return pinned;
    }

    void place(UUID portal, ClientLevel level, Entity entity, DeltaTracker delta, double x, double y, double z,
               float yaw, float pitch, Quaternionfc orient, Matrix4f projection) {
        if (level != placedIn || !portal.equals(placedFor)) {
            attributeProbe().reset();
            placedIn = level;
            placedFor = portal;
        }
        setLevel(level);
        setEntity(entity);
        update(delta);
        setRotation(yaw, pitch);
        setPosition(x, y, z);
        orientation.set(orient);
        viewRotation.rotation(new Quaternionf(orient).conjugate());
        frustum = new Frustum(viewRotation, projection);
        frustum.prepare(x, y, z);
        attributeProbe().tick(level, position());
    }

    @Override
    public Quaternionf rotation() {
        return orientation;
    }

    @Override
    public Matrix4f getViewRotationMatrix(Matrix4f dest) {
        return dest.set(viewRotation);
    }

    @Override
    public Frustum getCullFrustum() {
        return frustum;
    }
}
*///?}
