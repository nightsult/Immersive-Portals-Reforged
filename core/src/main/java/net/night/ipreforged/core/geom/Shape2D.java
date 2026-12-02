package net.night.ipreforged.core.geom;

public sealed interface Shape2D permits RectShape, RectUnionShape, PolygonShape {

    String kind();

    boolean contains(double u, double v);

    Rect2D bounds();

    double area();

    double[] triangles();

    boolean overlaps(Rect2D rect);

    Shape2D scaled(double su, double sv);

    Shape2D translated(double du, double dv);

    default boolean isRectangular() {
        return false;
    }

    default int triangleCount() {
        return triangles().length / 6;
    }
}
