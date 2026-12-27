package dev.blank;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The thing with no name. It never moves by itself: the Director places it. */
public class Tenant extends PathfinderMob {
    /** 0 = the tenant, 1 = a watcher (dark figure). */
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(Tenant.class, EntityDataSerializers.INT);
    /** When true you are allowed to look straight at it. */
    private static final EntityDataAccessor<Boolean> REVEALED =
            SynchedEntityData.defineId(Tenant.class, EntityDataSerializers.BOOLEAN);

    public Tenant(EntityType<? extends Tenant> type, Level level) {
        super(type, level);
        setNoAi(true);
        setSilent(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
        builder.define(REVEALED, false);
    }

    public int kind() { return entityData.get(KIND); }
    public void kind(int k) { entityData.set(KIND, k); }
    public boolean revealed() { return entityData.get(REVEALED); }
    public void reveal() { entityData.set(REVEALED, true); }

    public void face(Vec3 target) {
        float yaw = (float) (Math.toDegrees(Math.atan2(target.z - getZ(), target.x - getX())) - 90);
        turn(yaw);
    }

    public void turn(float yaw) {
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
}
