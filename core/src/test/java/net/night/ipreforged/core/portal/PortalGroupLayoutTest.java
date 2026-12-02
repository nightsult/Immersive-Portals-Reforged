package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.math.Vec3D;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalGroupLayoutTest {

    @Test
    void fullGroupHasFourConsistentMembers() {
        PortalSnapshot primary = PortalSnapshotTest.netherPortal();
        Map<GroupRole, PortalSnapshot> g = PortalGroupLayout.layout(primary, true, true);
        assertEquals(4, g.size());
        assertEquals(primary.id(), g.get(GroupRole.PRIMARY).id());
        assertEquals(PortalGroupLayout.memberId(primary.id(), GroupRole.REVERSE), g.get(GroupRole.REVERSE).id());
        assertNotEquals(g.get(GroupRole.REVERSE).id(), g.get(GroupRole.REVERSE_BACKFACE).id());
        assertEquals("minecraft:the_nether", g.get(GroupRole.REVERSE).dimension());
        assertEquals("minecraft:overworld", g.get(GroupRole.REVERSE_BACKFACE).targetDimension());
        Vec3D n = g.get(GroupRole.PRIMARY).frame().normal();
        assertTrue(n.approxEquals(g.get(GroupRole.BACKFACE).frame().normal().negate(), 1.0e-12));
    }

    @Test
    void oneWayOneSidedIsJustThePrimary() {
        PortalSnapshot primary = PortalSnapshotTest.netherPortal();
        assertEquals(1, PortalGroupLayout.layout(primary, false, false).size());
        assertEquals(2, PortalGroupLayout.layout(primary, true, false).size());
        assertEquals(2, PortalGroupLayout.layout(primary, false, true).size());
    }
}
