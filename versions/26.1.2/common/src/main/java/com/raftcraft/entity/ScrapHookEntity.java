package com.raftcraft.entity;

import com.raftcraft.registry.ModEntities;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Thrown scrap hook projectile that latches onto FloatingDebrisEntity (or floating items)
 * and pulls them across the ocean back to the player's raft.
 */
public class ScrapHookEntity extends Entity implements TraceableEntity {
    private static final EntityDataAccessor<Integer> LATCHED_ENTITY_ID =
            SynchedEntityData.defineId(ScrapHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ENTITY_ID =
            SynchedEntityData.defineId(ScrapHookEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> REELING =
            SynchedEntityData.defineId(ScrapHookEntity.class, EntityDataSerializers.BOOLEAN);

    private int waterFloatTicks = 0;
    private UUID ownerUUID;

    public ScrapHookEntity(EntityType<? extends ScrapHookEntity> type, Level level) {
        super(type, level);
    }

    public ScrapHookEntity(Level level, Player owner) {
        this(ModEntities.SCRAP_HOOK, level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LATCHED_ENTITY_ID, -1);
        builder.define(OWNER_ENTITY_ID, -1);
        builder.define(REELING, false);
    }

    public void setOwner(@Nullable Entity owner) {
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
            this.entityData.set(OWNER_ENTITY_ID, owner.getId());
        } else {
            this.ownerUUID = null;
            this.entityData.set(OWNER_ENTITY_ID, -1);
        }
    }

    @Override
    public @Nullable Entity getOwner() {
        int id = this.entityData.get(OWNER_ENTITY_ID);
        if (id >= 0) {
            Entity e = this.level().getEntity(id);
            if (e != null) return e;
        }
        if (this.ownerUUID != null && this.level() instanceof ServerLevel sw) {
            Entity e = sw.getEntity(this.ownerUUID);
            if (e != null) {
                this.entityData.set(OWNER_ENTITY_ID, e.getId());
            }
            return e;
        }
        return null;
    }

    public void shootFromRotation(Entity shooter, float xRot, float yRot, float z, float velocity, float inaccuracy) {
        float f = -Mth.sin(yRot * 0.017453292f) * Mth.cos(xRot * 0.017453292f);
        float f1 = -Mth.sin((xRot + z) * 0.017453292f);
        float f2 = Mth.cos(yRot * 0.017453292f) * Mth.cos(xRot * 0.017453292f);
        Vec3 dir = new Vec3(f, f1, f2).normalize().add(
                this.random.triangle(0.0, 0.0172275 * inaccuracy),
                this.random.triangle(0.0, 0.0172275 * inaccuracy),
                this.random.triangle(0.0, 0.0172275 * inaccuracy)
        ).scale(velocity);
        this.setDeltaMovement(dir);
        double horiz = dir.horizontalDistance();
        this.setYRot((float) (Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
        this.setXRot((float) (Mth.atan2(dir.y, horiz) * (180.0 / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    public int getLatchedEntityId() {
        return this.entityData.get(LATCHED_ENTITY_ID);
    }

    public void setLatchedEntityId(int id) {
        this.entityData.set(LATCHED_ENTITY_ID, id);
    }

    public boolean isReeling() {
        return this.entityData.get(REELING);
    }

    public void setReeling(boolean reeling) {
        this.entityData.set(REELING, reeling);
    }

    public Entity getLatchedEntity() {
        int id = getLatchedEntityId();
        return id >= 0 ? this.level().getEntity(id) : null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }

    @Override
    public void tick() {
        super.tick();
        Entity ownerEntity = this.getOwner();
        if (!(ownerEntity instanceof Player owner) || !owner.isAlive() || owner.level() != this.level()) {
            releaseLatched();
            this.discard();
            return;
        }

        if (this.distanceTo(owner) > 36.0) {
            setReeling(true);
        }

        if (!this.level().isClientSide()) {
            Entity latched = getLatchedEntity();
            if (latched != null && latched.isRemoved()) {
                setLatchedEntityId(-1);
                latched = null;
            }

            if (isReeling()) {
                Vec3 target = owner.getEyePosition().add(0, -0.4, 0);
                Vec3 dir = target.subtract(this.position());
                double dist = dir.length();

                if (dist <= 2.3) {
                    if (latched instanceof FloatingDebrisEntity debris && this.level() instanceof ServerLevel sw) {
                        debris.breakAndCollect(sw, owner.position(), owner);
                    } else if (latched instanceof ItemEntity item) {
                        item.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
                        item.setNoPickUpDelay();
                    }
                    this.discard();
                    return;
                }

                Vec3 pullVel = dir.normalize().scale(0.62);
                this.setDeltaMovement(pullVel);
                this.setPos(this.position().add(pullVel));

                if (latched != null) {
                    double targetY = latched instanceof FloatingDebrisEntity
                            ? Math.min(63.05, Math.max(62.62, this.getY() - 0.1))
                            : this.getY();
                    latched.setPos(this.getX(), targetY, this.getZ());
                    latched.setDeltaMovement(Vec3.ZERO);
                    if (this.level() instanceof ServerLevel sw && this.tickCount % 3 == 0) {
                        sw.sendParticles(ParticleTypes.SPLASH, latched.getX(), 62.95, latched.getZ(), 2, 0.2, 0.05, 0.2, 0.02);
                    }
                }
                return;
            }

            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult ehr) {
                Entity target = ehr.getEntity();
                if (target instanceof FloatingDebrisEntity || target instanceof ItemEntity) {
                    latchOnto(target);
                    return;
                }
            } else if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult) {
                setReeling(true);
            }

            if (latched == null) {
                AABB catchBox = this.getBoundingBox().inflate(0.75);
                List<Entity> candidates = this.level().getEntities(this, catchBox,
                        e -> (e instanceof FloatingDebrisEntity || e instanceof ItemEntity) && !e.isRemoved());
                if (!candidates.isEmpty()) {
                    latchOnto(candidates.get(0));
                    return;
                }
            }

            Vec3 vel = this.getDeltaMovement();
            if (this.isInWater() || this.getY() <= 62.78) {
                waterFloatTicks++;
                this.setDeltaMovement(vel.x * 0.72, (62.72 - this.getY()) * 0.25, vel.z * 0.72);
                if (waterFloatTicks == 1 && this.level() instanceof ServerLevel sw) {
                    sw.sendParticles(ParticleTypes.SPLASH, this.getX(), 62.95, this.getZ(), 6, 0.2, 0.1, 0.2, 0.05);
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.7f, 1.1f);
                }
                if (waterFloatTicks > 120) {
                    setReeling(true);
                }
            } else {
                this.setDeltaMovement(vel.x * 0.99, vel.y - 0.045, vel.z * 0.99);
            }

            this.move(MoverType.SELF, this.getDeltaMovement());
            Vec3 moved = this.getDeltaMovement();
            if (moved.lengthSqr() > 1.0E-5) {
                this.setYRot((float) (Mth.atan2(moved.x, moved.z) * (180.0 / Math.PI)));
                this.setXRot((float) (Mth.atan2(moved.y, moved.horizontalDistance()) * (180.0 / Math.PI)));
            }
        }
    }

    private void latchOnto(Entity target) {
        setLatchedEntityId(target.getId());
        setReeling(true);
        if (target instanceof FloatingDebrisEntity debris) {
            debris.setHooked(true);
        }
        this.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.9f, 0.9f);
    }

    private void releaseLatched() {
        Entity latched = getLatchedEntity();
        if (latched instanceof FloatingDebrisEntity debris) {
            debris.setHooked(false);
        }
    }

    protected boolean canHitEntity(Entity entity) {
        if (entity == this.getOwner()) return false;
        return entity instanceof FloatingDebrisEntity || entity instanceof ItemEntity;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.ownerUUID = input.read("Owner", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("Owner", UUIDUtil.CODEC, this.ownerUUID);
    }

    @Override
    public void onClientRemoval() {
        releaseLatched();
        super.onClientRemoval();
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseLatched();
        super.remove(reason);
    }
}
