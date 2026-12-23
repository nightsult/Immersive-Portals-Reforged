package net.night.ipreforged.core.portal;

public final class PortalFlags {

    private PortalFlags() {
    }

    public static final int VISIBLE = 1;
    public static final int TELEPORTABLE = 1 << 1;
    public static final int INTERACTABLE = 1 << 2;
    public static final int MIRROR = 1 << 3;
    public static final int CROSS_COLLISION = 1 << 4;
    public static final int SHOW_SELF = 1 << 5;
    public static final int FUSE_VIEW = 1 << 6;
    public static final int MERGEABLE = 1 << 7;
    public static final int SCALES_ENTITIES = 1 << 8;
    public static final int ROTATES_GRAVITY = 1 << 9;
    public static final int OCCLUSION_CULLABLE = 1 << 10;
    public static final int PLAYER_SPECIFIC = 1 << 11;
    public static final int FRAME_BOUND = 1 << 12;
    public static final int ANY_FRAME = 1 << 13;
    public static final int STEP_IN = 1 << 14;

    public static final int DEFAULTS = VISIBLE | TELEPORTABLE | INTERACTABLE | CROSS_COLLISION
        | MERGEABLE | SCALES_ENTITIES | OCCLUSION_CULLABLE;

    public static boolean has(int flags, int flag) {
        return (flags & flag) == flag;
    }

    public static int with(int flags, int flag, boolean on) {
        return on ? flags | flag : flags & ~flag;
    }
}
