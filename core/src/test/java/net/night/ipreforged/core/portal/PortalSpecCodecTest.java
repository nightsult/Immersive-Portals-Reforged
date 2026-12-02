package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.geom.CellMask2D;
import net.night.ipreforged.core.geom.PolygonShape;
import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalSpecCodecTest {

    static PortalSpec sample() {
        return new PortalSpec(UUID.randomUUID(), GroupRole.PRIMARY, new Vec3D(10.5, 64.25, -3.125),
            Quat.axisAngleDegrees(Vec3D.UNIT_Y, 90), RectShape.centered(2, 3), "minecraft:the_nether",
            new Vec3D(1.3125, 70, -0.5), Quat.axisAngleDegrees(new Vec3D(0, 1, 1), 33), 0.125,
            PortalFlags.DEFAULTS, null);
    }

    @Test
    void roundTripIsExact() {
        PortalSpec s = sample();
        PortalSpec back = PortalSpecCodec.decode(PortalSpecCodec.encode(s));
        assertEquals(s, back);
        assertEquals(s, PortalSpecCodec.decodeText(PortalSpecCodec.encodeText(s)));
    }

    @Test
    void roundTripOtherShapesAndOwner() {
        CellMask2D m = new CellMask2D(3, 3);
        m.set(0, 0, true);
        m.set(1, 0, true);
        m.set(0, 1, true);
        PortalSpec base = sample();
        PortalSpec union = new PortalSpec(base.group(), GroupRole.REVERSE, base.origin(), base.orientation(),
            m.toCenteredShape(), base.targetDimension(), base.exitOrigin(), base.rotation(), 2.0,
            PortalFlags.VISIBLE, UUID.randomUUID());
        assertEquals(union, PortalSpecCodec.decode(PortalSpecCodec.encode(union)));
        PortalSpec poly = new PortalSpec(base.group(), GroupRole.BACKFACE, base.origin(), base.orientation(),
            PolygonShape.ellipse(3, 2, 24), base.targetDimension(), base.exitOrigin(), base.rotation(), 1.0, 0, null);
        assertEquals(poly, PortalSpecCodec.decode(PortalSpecCodec.encode(poly)));
    }

    @Test
    void textFormIsCompact() {
        assertTrue(PortalSpecCodec.encodeText(sample()).length() < 400);
    }

    @Test
    void rejectsGarbageAndFutureVersions() {
        assertThrows(IllegalArgumentException.class, () -> PortalSpecCodec.decode(new byte[]{1, 2, 3}));
        byte[] good = PortalSpecCodec.encode(sample());
        byte[] future = Arrays.copyOf(good, good.length);
        future[0] = 99;
        assertThrows(IllegalArgumentException.class, () -> PortalSpecCodec.decode(future));
        assertThrows(IllegalArgumentException.class, () -> PortalSpecCodec.decodeText("@@not base64@@"));
    }

    @Test
    void snapshotRoundTripThroughSpec() {
        PortalSpec s = sample();
        PortalSnapshot snap = s.toSnapshot(s.group(), "minecraft:overworld");
        PortalSpec back = PortalSpec.fromSnapshot(snap, s.group(), s.role(), null);
        assertTrue(back.origin().approxEquals(s.origin(), 1.0e-9));
        assertTrue(back.rotation().sameRotation(s.rotation(), 1.0e-9));
        assertTrue(back.orientation().sameRotation(s.orientation(), 1.0e-9));
        assertEquals(s.scale(), back.scale(), 1.0e-12);
        assertTrue(back.exitOrigin().approxEquals(s.exitOrigin(), 1.0e-9));
    }
}
