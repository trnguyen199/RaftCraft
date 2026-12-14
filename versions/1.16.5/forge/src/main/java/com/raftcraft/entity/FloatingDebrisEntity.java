package com.raftcraft.entity;

import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import java.util.Random;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Floating ocean crate, barrel, driftwood, or plastic bundle drifting North -> South (+Z).
 */
public class FloatingDebrisEntity extends Entity {
    public static final int VARIANT_CRATE = 0;
    public static final int VARIANT_BARREL = 1;
    public static final int VARIANT_DRIFTWOOD = 2;
    public static final int VARIANT_PLASTIC = 3;
    public static final int VARIANT_SUPPLY_CRATE = 4;

    private static final DataParameter<Integer> VARIANT =
            EntityDataManager.defineId(FloatingDebrisEntity.class, DataSerializers.INT);
    private static final DataParameter<Boolean> HOOKED =
            EntityDataManager.defineId(FloatingDebrisEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Float> BOB_PHASE =
            EntityDataManager.defineId(FloatingDebrisEntity.class, DataSerializers.FLOAT);

    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYaw;
    private int lerpSteps;

    public FloatingDebrisEntity(EntityType<? extends FloatingDebrisEntity> type, World level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYaw = yRot;
        this.lerpSteps = 4;
    }

    public static FloatingDebrisEntity create(ServerWorld level, double x, double y, double z, int variant) {
        FloatingDebrisEntity entity = new FloatingDebrisEntity(ModEntities.FLOATING_DEBRIS, level);
        entity.setPos(x, y, z);
        entity.setVariant(variant);
        entity.setBobPhase(level.random.nextFloat() * 6.283f);
        entity.yRot = level.random.nextFloat() * 360.0f;
        return entity;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(VARIANT, VARIANT_CRATE);
        this.entityData.define(HOOKED, false);
        this.entityData.define(BOB_PHASE, 0.0f);
    }

    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, Math.max(0, Math.min(4, variant)));
    }

    public boolean isHooked() {
        return this.entityData.get(HOOKED);
    }

    public void setHooked(boolean hooked) {
        this.entityData.set(HOOKED, hooked);
    }

    public float getBobPhase() {
        return this.entityData.get(BOB_PHASE);
    }

    public void setBobPhase(float phase) {
        this.entityData.set(BOB_PHASE, phase);
    }

    @Override
    public boolean isPickable() {
        return !this.removed;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        World level = this.level;

        if (!level.isClientSide && level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            if (this.getZ() > 85.0 || this.tickCount > 4800) {
                this.remove();
                return;
            }

            if (!isHooked()) {
                double speed = 0.05;
                RaftWorldState state = RaftWorldState.get(sw);
                if (state.hasActiveSail()) {
                    speed *= 1.35;
                }

                // Float visibly on top of sea level (water surface is Y=62.88..63.0)
                double targetY = 62.62;
                double dy = (targetY - this.getY()) * 0.25;
                double vx = 0.0;

                // Steer gently around solid obstacles (islands/raft planks) so crates keep flowing
                if (this.horizontalCollision) {
                    vx = (this.getX() >= 0.0) ? 0.04 : -0.04;
                }

                this.setDeltaMovement(vx, dy, speed);
                this.move(MoverType.SELF, this.getDeltaMovement());
            }
        } else {
            if (this.lerpSteps > 0) {
                double nx = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
                double ny = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
                double nz = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
                float nyaw = this.yRot + (float) (MathHelper.wrapDegrees(this.lerpYaw - this.yRot) / this.lerpSteps);
                this.lerpSteps--;
                this.setPos(nx, ny, nz);
                this.yRot = nyaw;
            }
            if (this.tickCount % 16 == 0) {
                level.addParticle(ParticleTypes.FISHING,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.4,
                        62.96,
                        this.getZ() - 0.45,
                        0.0, 0.01, 0.12);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source) || this.removed) {
            return false;
        }
        if (this.level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) this.level;
            PlayerEntity collector = source.getEntity() instanceof PlayerEntity ? (PlayerEntity) source.getEntity() : null;
            breakAndCollect(sw, this.position(), collector);
        }
        return true;
    }

    public List<ItemStack> generateLoot(Random random, boolean sailBoost) {
        List<ItemStack> drops = new ArrayList<>();
        int variant = getVariant();
        switch (variant) {
            case VARIANT_CRATE:
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.IRON_NAIL, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.65f) drops.add(new ItemStack(ModItems.PALM_LEAF, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.25f) drops.add(new ItemStack(ModItems.COCONUT, 1));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(Items.GLASS_BOTTLE, 1));
                if (random.nextFloat() < 0.15f) drops.add(new ItemStack(Items.POTATO, 1));
                break;
            case VARIANT_BARREL:
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 1 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 1 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.VINE_ROPE, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.30f) drops.add(new ItemStack(Items.COD, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(ModItems.SEA_WATER_BOTTLE, 1));
                if (random.nextFloat() < (sailBoost ? 0.28f : 0.16f)) drops.add(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1));
                break;
            case VARIANT_DRIFTWOOD:
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PALM_LEAF, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.25f) drops.add(new ItemStack(Items.STICK, 2));
                break;
            case VARIANT_PLASTIC:
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 2 + random.nextInt(3)));
                if (random.nextFloat() < 0.55f) drops.add(new ItemStack(ModItems.VINE_ROPE, 1));
                if (random.nextFloat() < 0.30f) drops.add(new ItemStack(Items.GLASS_BOTTLE, 1));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(Items.MELON_SEEDS, 1));
                break;
            case VARIANT_SUPPLY_CRATE:
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 3 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.IRON_NAIL, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 2));
                if (random.nextFloat() < (sailBoost ? 0.80f : 0.60f)) {
                    drops.add(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1));
                }
                if (random.nextFloat() < 0.45f) drops.add(new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.35f) drops.add(new ItemStack(ModItems.COCONUT, 1 + random.nextInt(2)));
                break;
            default:
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 2));
                break;
        }
        return drops;
    }

    public void breakAndCollect(ServerWorld level, Vector3d dropPos, PlayerEntity collector) {
        if (this.removed) return;
        boolean sailBoost = RaftWorldState.get(level).hasActiveSail();
        List<ItemStack> loot = generateLoot(level.random, sailBoost);

        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.NEUTRAL, 0.55f, 1.25f);
        level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.3, 0.2, 0.3, 0.05);

        for (ItemStack stack : loot) {
            if (collector != null && collector.inventory.add(stack.copy())) {
                continue;
            }
            this.spawnAtLocation(stack, 0.25f);
        }
        this.remove();
    }

    public boolean collectIntoInventory(ServerWorld level, IInventory container) {
        if (this.removed) return false;
        boolean sailBoost = RaftWorldState.get(level).hasActiveSail();
        List<ItemStack> loot = generateLoot(level.random, sailBoost);
        boolean insertedAny = false;

        for (ItemStack stack : loot) {
            ItemStack remaining = insertIntoInv(container, stack);
            if (!remaining.isEmpty() && remaining.getCount() < stack.getCount()) {
                insertedAny = true;
            } else if (remaining.isEmpty()) {
                insertedAny = true;
            }
            if (!remaining.isEmpty()) {
                this.spawnAtLocation(remaining, 0.2f);
            }
        }

        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BUCKET_FILL, SoundCategory.BLOCKS, 0.7f, 1.15f);
        level.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.3, 0.2, 0.3, 0.03);
        this.remove();
        return insertedAny;
    }

    public static ItemStack insertIntoInv(IInventory inv, ItemStack stack) {
        ItemStack copy = stack.copy();
        int size = inv.getContainerSize();
        // First merge into existing stacks
        for (int i = 0; i < size && !copy.isEmpty(); i++) {
            ItemStack slot = inv.getItem(i);
            if (!slot.isEmpty() && (ItemStack.isSame(slot, copy) && ItemStack.tagMatches(slot, copy))) {
                int space = Math.min(slot.getMaxStackSize(), inv.getMaxStackSize()) - slot.getCount();
                if (space > 0) {
                    int move = Math.min(space, copy.getCount());
                    slot.grow(move);
                    copy.shrink(move);
                    inv.setChanged();
                }
            }
        }
        // Then put into empty slots
        for (int i = 0; i < size && !copy.isEmpty(); i++) {
            if (inv.getItem(i).isEmpty()) {
                int move = Math.min(copy.getCount(), inv.getMaxStackSize());
                inv.setItem(i, copy.split(move));
                inv.setChanged();
            }
        }
        return copy;
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT tag) {
        setVariant(tag.getInt("Variant"));
        setHooked(tag.getBoolean("Hooked"));
        setBobPhase(tag.getFloat("BobPhase"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        tag.putInt("Variant", getVariant());
        tag.putBoolean("Hooked", isHooked());
        tag.putFloat("BobPhase", getBobPhase());
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
