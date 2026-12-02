package net.night.ipreforged.core.portal;

import net.night.ipreforged.core.geom.PolygonShape;
import net.night.ipreforged.core.geom.Rect2D;
import net.night.ipreforged.core.geom.RectShape;
import net.night.ipreforged.core.geom.RectUnionShape;
import net.night.ipreforged.core.geom.Shape2D;
import net.night.ipreforged.core.math.Quat;
import net.night.ipreforged.core.math.Vec3D;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public final class PortalSpecCodec {

    public static final int VERSION = 1;

    public static final int MAX_SHAPE_ELEMENTS = 4096;
    public static final int MAX_DIMENSION_LENGTH = 256;

    private static final int SHAPE_RECT = 0;
    private static final int SHAPE_RECT_UNION = 1;
    private static final int SHAPE_POLYGON = 2;

    private PortalSpecCodec() {
    }

    public static byte[] encode(PortalSpec spec) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(160);
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            writeUuid(out, spec.group());
            out.writeByte(spec.role().ordinal());
            writeVec(out, spec.origin());
            writeQuat(out, spec.orientation());
            writeShape(out, spec.shape());
            out.writeUTF(spec.targetDimension());
            writeVec(out, spec.exitOrigin());
            writeQuat(out, spec.rotation());
            out.writeDouble(spec.scale());
            out.writeInt(spec.flags());
            out.writeBoolean(spec.owner() != null);
            if (spec.owner() != null) {
                writeUuid(out, spec.owner());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    public static PortalSpec decode(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readUnsignedByte();
            if (version < 1 || version > VERSION) {
                throw new IllegalArgumentException("unsupported portal format version " + version);
            }
            UUID group = readUuid(in);
            int roleIndex = in.readUnsignedByte();
            GroupRole[] roles = GroupRole.values();
            if (roleIndex >= roles.length) {
                throw new IllegalArgumentException("bad role " + roleIndex);
            }
            Vec3D origin = readVec(in);
            Quat orientation = readQuat(in);
            Shape2D shape = readShape(in);
            String target = in.readUTF();
            if (target.isEmpty() || target.length() > MAX_DIMENSION_LENGTH) {
                throw new IllegalArgumentException("bad dimension id");
            }
            Vec3D exit = readVec(in);
            Quat rotation = readQuat(in);
            double scale = in.readDouble();
            int flags = in.readInt();
            UUID owner = in.readBoolean() ? readUuid(in) : null;
            return new PortalSpec(group, roles[roleIndex], origin, orientation, shape, target, exit, rotation, scale, flags, owner);
        } catch (IOException e) {
            throw new IllegalArgumentException("truncated portal data", e);
        } catch (RuntimeException e) {
            if (e instanceof IllegalArgumentException) {
                throw e;
            }
            throw new IllegalArgumentException("corrupt portal data", e);
        }
    }

    public static String encodeText(PortalSpec spec) {
        return Base64.getEncoder().withoutPadding().encodeToString(encode(spec));
    }

    public static PortalSpec decodeText(String text) {
        try {
            return decode(Base64.getDecoder().decode(text));
        } catch (IllegalArgumentException e) {
            throw e;
        }
    }

    private static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    private static UUID readUuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }

    private static void writeVec(DataOutputStream out, Vec3D v) throws IOException {
        out.writeDouble(v.x());
        out.writeDouble(v.y());
        out.writeDouble(v.z());
    }

    private static Vec3D readVec(DataInputStream in) throws IOException {
        return new Vec3D(in.readDouble(), in.readDouble(), in.readDouble());
    }

    private static void writeQuat(DataOutputStream out, Quat q) throws IOException {
        out.writeDouble(q.w());
        out.writeDouble(q.x());
        out.writeDouble(q.y());
        out.writeDouble(q.z());
    }

    private static Quat readQuat(DataInputStream in) throws IOException {
        Quat q = new Quat(in.readDouble(), in.readDouble(), in.readDouble(), in.readDouble());
        if (!(q.normSquared() > 1.0e-12) || !Double.isFinite(q.normSquared())) {
            throw new IllegalArgumentException("bad quaternion");
        }
        return q.normalized();
    }

    private static void writeShape(DataOutputStream out, Shape2D shape) throws IOException {
        if (shape instanceof RectShape r) {
            out.writeByte(SHAPE_RECT);
            writeRect(out, r.rect());
        } else if (shape instanceof RectUnionShape u) {
            out.writeByte(SHAPE_RECT_UNION);
            out.writeInt(u.parts().size());
            for (Rect2D p : u.parts()) {
                writeRect(out, p);
            }
        } else if (shape instanceof PolygonShape p) {
            out.writeByte(SHAPE_POLYGON);
            double[] c = p.coordinates();
            out.writeInt(c.length / 2);
            for (double d : c) {
                out.writeDouble(d);
            }
        } else {
            throw new IllegalArgumentException("unknown shape " + shape.kind());
        }
    }

    private static Shape2D readShape(DataInputStream in) throws IOException {
        int kind = in.readUnsignedByte();
        switch (kind) {
            case SHAPE_RECT:
                return new RectShape(readRect(in));
            case SHAPE_RECT_UNION: {
                int n = in.readInt();
                checkCount(n, 1);
                List<Rect2D> parts = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    parts.add(readRect(in));
                }
                return RectUnionShape.of(parts);
            }
            case SHAPE_POLYGON: {
                int n = in.readInt();
                checkCount(n, 3);
                double[] c = new double[n * 2];
                for (int i = 0; i < c.length; i++) {
                    c[i] = in.readDouble();
                    if (!Double.isFinite(c[i])) {
                        throw new IllegalArgumentException("non-finite vertex");
                    }
                }
                return PolygonShape.of(c);
            }
            default:
                throw new IllegalArgumentException("unknown shape kind " + kind);
        }
    }

    private static void checkCount(int n, int min) {
        if (n < min || n > MAX_SHAPE_ELEMENTS) {
            throw new IllegalArgumentException("bad shape element count " + n);
        }
    }

    private static void writeRect(DataOutputStream out, Rect2D r) throws IOException {
        out.writeDouble(r.minU());
        out.writeDouble(r.minV());
        out.writeDouble(r.maxU());
        out.writeDouble(r.maxV());
    }

    private static Rect2D readRect(DataInputStream in) throws IOException {
        double a = in.readDouble(), b = in.readDouble(), c = in.readDouble(), d = in.readDouble();
        if (!Double.isFinite(a) || !Double.isFinite(b) || !Double.isFinite(c) || !Double.isFinite(d)) {
            throw new IllegalArgumentException("non-finite rect");
        }
        return new Rect2D(a, b, c, d);
    }
}
