package net.night.ipreforged.core.geom;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShapeTest {

    private static double triangleArea(double[] t) {
        double sum = 0;
        for (int i = 0; i < t.length; i += 6) {
            sum += 0.5 * ((t[i + 2] - t[i]) * (t[i + 5] - t[i + 1]) - (t[i + 4] - t[i]) * (t[i + 3] - t[i + 1]));
        }
        return sum;
    }

    @Test
    void rectangleBasics() {
        RectShape r = RectShape.centered(2, 3);
        assertTrue(r.contains(0.9, 1.4));
        assertFalse(r.contains(1.1, 0));
        assertEquals(6, r.area(), 1.0e-12);
        assertEquals(6, triangleArea(r.triangles()), 1.0e-12);
    }

    @Test
    void ellipseTriangulationCoversArea() {
        PolygonShape e = PolygonShape.ellipse(4, 2, 32);
        assertTrue(e.contains(0, 0));
        assertFalse(e.contains(1.9, 0.9));
        assertEquals(e.area(), triangleArea(e.triangles()), 1.0e-9);
        assertEquals(30, e.triangleCount());
    }

    @Test
    void concavePolygonTriangulation() {
        PolygonShape l = PolygonShape.of(new double[]{0, 0, 0, 3, 1, 3, 1, 1, 3, 1, 3, 0});
        assertEquals(5, l.area(), 1.0e-12);
        assertEquals(5, triangleArea(l.triangles()), 1.0e-9);
        assertTrue(l.contains(0.5, 2.5));
        assertFalse(l.contains(2, 2));
    }

    @Test
    void polygonOverlapsRect() {
        PolygonShape tri = PolygonShape.of(new double[]{0, 0, 4, 0, 0, 4});
        assertTrue(tri.overlaps(new Rect2D(0.5, 0.5, 1, 1)));
        assertFalse(tri.overlaps(new Rect2D(3, 3, 4, 4)));
    }

    @Test
    void cellMaskGreedyRectanglesCoverExactly() {
        CellMask2D m = new CellMask2D(5, 4);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 5; x++) {
                m.set(x, y, true);
            }
        }
        m.set(2, 1, false);
        m.set(2, 2, false);
        List<int[]> rects = m.greedyRectangles();
        int covered = 0;
        for (int[] r : rects) {
            covered += r[2] * r[3];
        }
        assertEquals(m.count(), covered);
        Shape2D shape = m.toCenteredShape();
        assertInstanceOf(RectUnionShape.class, shape);
        assertEquals(18, shape.area(), 1.0e-12);
        assertFalse(shape.contains(0.0, 0.0));
        assertTrue(shape.contains(-2.0, 0.0));
    }

    @Test
    void cellMaskSymmetries() {
        CellMask2D l = new CellMask2D(2, 3);
        l.set(0, 0, true);
        l.set(0, 1, true);
        l.set(0, 2, true);
        l.set(1, 0, true);
        CellMask2D r = l.rotatedCcw();
        assertEquals(3, r.width());
        assertEquals(2, r.height());
        assertEquals(4, r.count());
        assertEquals(l, r.rotatedCcw().rotatedCcw().rotatedCcw());
        assertEquals(l, l.mirroredU().mirroredU());
    }

    @Test
    void scaledShapesStayValid() {
        RectShape r = RectShape.centered(2, 2).scaled(-3, 1);
        assertEquals(12, r.area(), 1.0e-12);
        PolygonShape p = PolygonShape.ellipse(2, 2, 12).scaled(-1, 1);
        assertEquals(p.area(), triangleArea(p.triangles()), 1.0e-9);
    }
}
