package com.raftcraft.entity;

import com.raftcraft.registry.ModEntities;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import javax.annotation.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Thrown scrap hook projectile that latches onto FloatingDebrisEntity (or floating items)
 * and pulls them across the ocean back to the player's raft.
 */
public class ScrapHookEntity extends Entity  {
    private static final DataParameter<Integer> LATCHED_ENTITY_ID =
            EntityDataManager.defineId(ScrapHookEntity.class, DataSerializers.INT);
    private static final DataParameter<Integer> OWNER_ENTITY_ID =
            EntityDataManager.defineId(ScrapHookEntity.class, DataSerializers.INT);
    private static final DataParameter<Boolean> REELING =
            EntityDataManager.defineId(ScrapHookEntity.class, DataSerializers.BOOLEAN);

    private int waterFloatTicks = 0;
    private UUID ownerUUID;

    public ScrapHookEntity(EntityType<? extends ScrapHookEntity> type, World level) {
        super(type, level);
        this.noCulling = true;
    }

    public ScrapHookEntity(World level, PlayerEntity owner) {
        this(ModEntities.SCRAP_HOOK, level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LATCHED_ENTITY_ID, -1);
        this.entityData.define(OWNER_ENTITY_ID, -1);
        this.entityData.define(REELING, false);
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

    public @Nullable Entity getOwner() {
        int id = this.entityData.get(OWNER_ENTITY_ID);
        if (id >= 0) {
            Entity e = this.level.getEntity(id);
            if (e != null) return e;
        }
        if (this.ownerUUID != null && this.level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) this.level;
            Entity e = sw.getEntity(this.ownerUUID);
            if (e != null) {
                this.entityData.set(OWNER_ENTITY_ID, e.getId());
            }
            return e;
        }
        return null;
    }

    public void shootFromRotation(Entity shooter, float xRot, float yRot, float z, float velocity, float inaccuracy) {
        float f = -MathHelper.sin(yRot * 0.017453292f) * MathHelper.cos(xRot * 0.017453292f);
        float f1 = -MathHelper.sin((xRot + z) * 0.017453292f);
        float f2 = MathHelper.cos(yRot * 0.017453292f) * MathHelper.cos(xRot * 0.017453292f);
        Vector3d dir = new Vector3d(f, f1, f2).normalize().add(
                this.random.nextGaussian() * 0.0075 * inaccuracy,
                this.random.nextGaussian() * 0.0075 * inaccuracy,
                this.random.nextGaussian() * 0.0075 * inaccuracy
        ).scale(velocity);
        this.setDeltaMovement(dir);
        double horiz = MathHelper.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.yRot = (float) (MathHelper.atan2(dir.x, dir.z) * (180.0 / Math.PI));
        this.xRot = (float) (MathHelper.atan2(dir.y, horiz) * (180.0 / Math.PI));
        this.yRotO = this.yRot;
        this.xRotO = this.xRot;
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
        return id >= 0 ? this.level.getEntity(id) : null;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }

    @Override
    public void tick() {
        super.tick();
        Entity ownerEntity = this.getOwner();
        if (!(ownerEntity instanceof PlayerEntity) || !ownerEntity.isAlive() || ownerEntity.level != this.level) {
            releaseLatched();
            this.remove();
            return;
        }
        PlayerEntity owner = (PlayerEntity) ownerEntity;

        if (this.distanceTo(owner) > 36.0) {
            setReeling(true);
        }

        if (!this.level.isClientSide) {
            Entity latched = getLatchedEntity();
            if (latched != null && latched.removed) {
                setLatchedEntityId(-1);
                latched = null;
            }

            if (isReeling()) {
                Vector3d target = owner.getEyePosition(1.0f).add(0, -0.4, 0);
                Vector3d dir = target.subtract(this.position());
                double dist = dir.length();

                if (dist <= 2.3) {
                    if (latched instanceof FloatingDebrisEntity && this.level instanceof ServerWorld) {
                        ServerWorld sw = (ServerWorld) this.level;
                        ((FloatingDebrisEntity) latched).breakAndCollect(sw, owner.position(), owner);
                    } else if (latched instanceof ItemEntity) {
                        ItemEntity item = (ItemEntity) latched;
                        item.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
                        item.setNoPickUpDelay();
                    }
                    this.remove();
                    return;
                }

                Vector3d pullVel = dir.normalize().scale(0.62);
                this.setDeltaMovement(pullVel);
                this.setPos(this.getX() + pullVel.x, this.getY() + pullVel.y, this.getZ() + pullVel.z);

                if (latched != null) {
                    double targetY = latched instanceof FloatingDebrisEntity
                            ? Math.min(63.05, Math.max(62.62, this.getY() - 0.1))
                            : this.getY();
                    latched.setPos(this.getX(), targetY, this.getZ());
                    latched.setDeltaMovement(Vector3d.ZERO);
                    if (this.level instanceof ServerWorld && this.tickCount % 3 == 0) {
                        ServerWorld sw = (ServerWorld) this.level;
                        sw.sendParticles(ParticleTypes.SPLASH, latched.getX(), 62.95, latched.getZ(), 2, 0.2, 0.05, 0.2, 0.02);
                    }
                }
                return;
            }

            RayTraceResult hit = ProjectileHelper.getHitResult(this, this::canHitEntity);
            if (hit.getType() == RayTraceResult.Type.ENTITY && hit instanceof EntityRayTraceResult) {
                EntityRayTraceResult ehr = (EntityRayTraceResult) hit;
                Entity target = ehr.getEntity();
                if (target instanceof FloatingDebrisEntity || target instanceof ItemEntity) {
                    latchOnto(target);
                    return;
                }
            } else if (hit.getType() == RayTraceResult.Type.BLOCK && hit instanceof BlockRayTraceResult) {
                setReeling(true);
            }

            if (latched == null) {
                AxisAlignedBB catchBox = this.getBoundingBox().inflate(0.75);
                List<Entity> candidates = this.level.getEntities(this, catchBox,
                        e -> (e instanceof FloatingDebrisEntity || e instanceof ItemEntity) && !e.removed);
                if (!candidates.isEmpty()) {
                    latchOnto(candidates.get(0));
                    return;
                }
            }

            Vector3d vel = this.getDeltaMovement();
            if (this.isInWater() || this.getY() <= 62.78) {
                waterFloatTicks++;
                this.setDeltaMovement(vel.x * 0.72, (62.72 - this.getY()) * 0.25, vel.z * 0.72);
                if (waterFloatTicks == 1 && this.level instanceof ServerWorld) {
                    ServerWorld sw = (ServerWorld) this.level;
                    sw.sendParticles(ParticleTypes.SPLASH, this.getX(), 62.95, this.getZ(), 6, 0.2, 0.1, 0.2, 0.05);
                    this.level.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.FISHING_BOBBER_SPLASH, SoundCategory.NEUTRAL, 0.7f, 1.1f);
                }
                if (waterFloatTicks > 120) {
                    setReeling(true);
                }
            } else {
                this.setDeltaMovement(vel.x * 0.99, vel.y - 0.045, vel.z * 0.99);
            }

            this.move(MoverType.SELF, this.getDeltaMovement());
            Vector3d moved = this.getDeltaMovement();
            if (moved.lengthSqr() > 1.0E-5) {
                this.yRot = (float) (MathHelper.atan2(moved.x, moved.z) * (180.0 / Math.PI));
                this.xRot = (float) (MathHelper.atan2(moved.y, MathHelper.sqrt(moved.x * moved.x + moved.z * moved.z)) * (180.0 / Math.PI));
            }
        }
    }

    private void latchOnto(Entity target) {
        setLatchedEntityId(target.getId());
        setReeling(true);
        if (target instanceof FloatingDebrisEntity) {
            FloatingDebrisEntity debris = (FloatingDebrisEntity) target;
            debris.setHooked(true);
        }
        this.level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.FISHING_BOBBER_RETRIEVE, SoundCategory.PLAYERS, 0.9f, 0.9f);
    }

    private void releaseLatched() {
        Entity latched = getLatchedEntity();
        if (latched instanceof FloatingDebrisEntity) {
            FloatingDebrisEntity debris = (FloatingDebrisEntity) latched;
            debris.setHooked(false);
        }
    }

    protected boolean canHitEntity(Entity entity) {
        if (entity == this.getOwner()) return false;
        return entity instanceof FloatingDebrisEntity || entity instanceof ItemEntity;
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUUID = tag.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        if (this.ownerUUID != null) {
            tag.putUUID("Owner", this.ownerUUID);
        }
    }

    @Override
    public void remove() {
        releaseLatched();
        super.remove();
    }

    @Override
    public net.minecraft.network.IPacket<?> getAddEntityPacket() {
        return net.minecraftforge.fml.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
