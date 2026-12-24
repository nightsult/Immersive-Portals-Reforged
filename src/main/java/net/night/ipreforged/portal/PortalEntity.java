package net.night.ipreforged.portal;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.night.ipreforged.Reforged;
import net.night.ipreforged.bridge.Convert;
import net.night.ipreforged.core.math.Vec3D;
import net.night.ipreforged.core.portal.GroupRole;
import net.night.ipreforged.core.portal.PortalFlags;
import net.night.ipreforged.core.portal.PortalSnapshot;
import net.night.ipreforged.core.portal.PortalSpec;
import net.night.ipreforged.core.portal.PortalSpecCodec;
import net.night.ipreforged.server.NetherPortalHandler;
import net.night.ipreforged.server.TeleportHandler;

//? if >=1.21.6 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.nbt.CompoundTag;
//?}
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

public class PortalEntity extends Entity {

    private static final EntityDataAccessor<String> SPEC_DATA =
        SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.STRING);
    private static final String SPEC_KEY = "ipreforged_spec";
    private static final double BOX_MARGIN = 0.01;

    private PortalSpec spec;
    private PortalSnapshot snapshot;

    public PortalEntity(EntityType<? extends PortalEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public PortalSpec spec() {
        return spec;
    }

    public PortalSnapshot snapshot() {
        PortalSnapshot s = snapshot;
        if (s == null && spec != null) {
            s = spec.toSnapshot(getUUID(), Convert.dimensionId(level().dimension()));
            snapshot = s;
        }
        return s;
    }

    public void setSpec(PortalSpec newSpec) {
        applySpec(newSpec);
        this.entityData.set(SPEC_DATA, PortalSpecCodec.encodeText(newSpec));
    }

    private void applySpec(PortalSpec newSpec) {
        this.spec = newSpec;
        this.snapshot = null;
        Vec3D o = newSpec.origin();
        this.setPos(o.x(), o.y(), o.z());
    }

    private void loadSpecText(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        try {
            applySpec(PortalSpecCodec.decodeText(text));
        } catch (IllegalArgumentException e) {
            Reforged.LOG.warn("Ignoring corrupt portal data on {}: {}", getUUID(), e.getMessage());
        }
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPEC_DATA, "");
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        this.entityData.define(SPEC_DATA, "");
    }
    *///?}

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SPEC_DATA.equals(key) && level().isClientSide()) {
            loadSpecText(this.entityData.get(SPEC_DATA));
        }
    }

    //? if >=1.21.6 {
    /*@Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getString(SPEC_KEY).ifPresent(this::loadAndSync);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (spec != null) {
            output.putString(SPEC_KEY, PortalSpecCodec.encodeText(spec));
        }
    }
    *///?} else {
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains(SPEC_KEY)) {
            loadAndSync(tag.getString(SPEC_KEY));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (spec != null) {
            tag.putString(SPEC_KEY, PortalSpecCodec.encodeText(spec));
        }
    }
    //?}

    private void loadAndSync(String text) {
        loadSpecText(text);
        if (spec != null) {
            this.entityData.set(SPEC_DATA, PortalSpecCodec.encodeText(spec));
        }
    }

    @Override
    public void tick() {
        this.tickCount++;
        if (!level().isClientSide()) {
            if (spec == null) {
                if (this.tickCount > 40) {
                    Reforged.LOG.warn("Removing portal {} without data", getUUID());
                    this.discard();
                }
                return;
            }
            TeleportHandler.markActive(this);
            if (PortalFlags.has(spec.flags(), PortalFlags.STEP_IN) && level() instanceof ServerLevel server) {
                TeleportHandler.stepIn(server, snapshot(), spec.owner());
            }
            if (this.tickCount % 20 == 0 && keepsFrame() && level() instanceof ServerLevel server) {
                if (NetherPortalHandler.frameIntact(server, snapshot())) {
                    NetherPortalHandler.repairLight(server, snapshot());
                    NetherPortalHandler.fillLight(server, snapshot());
                } else {
                    NetherPortalHandler.breakGate(server, spec.group());
                }
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (reason.shouldDestroy() && spec != null && keepsFrame() && level() instanceof ServerLevel server) {
            NetherPortalHandler.clearLight(server, snapshot());
        }
    }

    private boolean keepsFrame() {
        return PortalFlags.has(spec.flags(), PortalFlags.FRAME_BOUND)
            && (spec.role() == GroupRole.PRIMARY || spec.role() == GroupRole.REVERSE);
    }

    //? if >=26.1 {
    /*@Override
    protected AABB makeBoundingBox(Vec3 pos) {
        return surfaceBox(pos);
    }
    *///?} else {
    @Override
    protected AABB makeBoundingBox() {
        return surfaceBox(position());
    }
    //?}

    private AABB surfaceBox(Vec3 pos) {
        PortalSpec s = spec;
        if (s == null) {
            return new AABB(pos.x - 0.05, pos.y - 0.05, pos.z - 0.05, pos.x + 0.05, pos.y + 0.05, pos.z + 0.05);
        }
        PortalSnapshot snap = s.toSnapshot(getUUID(), "unused");
        Vec3D shift = new Vec3D(pos.x, pos.y, pos.z).sub(s.origin());
        return Convert.box(snap.bounds().offset(shift).inflate(BOX_MARGIN));
    }

    //? if >=1.21.2 {
    /*@Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }
    *///?} else {
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }
    //?}

    //? if >=1.21 {
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }
    //?} else {
    /*@Override
    public boolean canChangeDimensions() {
        return false;
    }
    *///?}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSq) {
        return distanceSq < 512.0 * 512.0;
    }
}
