package net.night.ipreforged.client.view;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.bridge.Ids;
import net.night.ipreforged.compat.RendererCompat;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Frame3D;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.portal.PortalEntity;
//? if >=1.21.2 {
/*import net.minecraft.data.AtlasIds;
*///?} else {
import net.minecraft.client.renderer.texture.TextureAtlas;
//?}

import java.util.UUID;

final class PortalSurface {

    interface Corner {
        void put(float x, float y, float z, float u, float v);
    }

    private static final double EPSILON = 1.0e-4;

    private PortalSurface() {
    }

    static PortalSnapshot shownFor(PortalEntity entity) {
        if (!RendererCompat.viewsOff()) {
            return null;
        }
        PortalSnapshot portal = entity.snapshot();
        Minecraft mc = Minecraft.getInstance();
        if (portal == null || mc.level == null || portal.hasFlag(PortalFlags.MIRROR)
            || portal.targetDimension().equals(Convert.dimensionId(mc.level.dimension()))) {
            return null;
        }
        UUID owner = entity.spec() == null ? null : entity.spec().owner();
        if (owner != null && (mc.player == null || !owner.equals(mc.player.getUUID()))) {
            return null;
        }
        return portal;
    }

    static TextureAtlasSprite sprite() {
        //? if >=1.21.2 {
        /*return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
            .getSprite(Ids.parse("minecraft:block/nether_portal"));
        *///?} else {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
            .apply(Ids.parse("minecraft:block/nether_portal"));
        //?}
    }

    static void emit(PortalSnapshot portal, double x, double y, double z, TextureAtlasSprite sprite, Corner corner) {
        Shape2D shape = portal.shape();
        Rect2D bounds = shape.bounds();
        Frame3D frame = portal.frame();
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        for (double fromU = bounds.minU(); fromU < bounds.maxU() - EPSILON; fromU += 1.0) {
            double toU = Math.min(fromU + 1.0, bounds.maxU());
            float right = u0 + (u1 - u0) * (float) (toU - fromU);
            for (double fromV = bounds.minV(); fromV < bounds.maxV() - EPSILON; fromV += 1.0) {
                double toV = Math.min(fromV + 1.0, bounds.maxV());
                if (!shape.contains((fromU + toU) / 2.0, (fromV + toV) / 2.0)) {
                    continue;
                }
                float bottom = v0 + (v1 - v0) * (float) (toV - fromV);
                put(frame, fromU, fromV, x, y, z, u0, bottom, corner);
                put(frame, toU, fromV, x, y, z, right, bottom, corner);
                put(frame, toU, toV, x, y, z, right, v0, corner);
                put(frame, fromU, toV, x, y, z, u0, v0, corner);
            }
        }
    }

    private static void put(Frame3D frame, double u, double v, double x, double y, double z, float texU, float texV, Corner corner) {
        Vec3D p = frame.toWorld(u, v, 0.0);
        corner.put((float) (p.x() - x), (float) (p.y() - y), (float) (p.z() - z), texU, texV);
    }
}
