package com.raftcraft.entity;

import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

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

    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(FloatingDebrisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HOOKED =
            SynchedEntityData.defineId(FloatingDebrisEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BOB_PHASE =
            SynchedEntityData.defineId(FloatingDebrisEntity.class, EntityDataSerializers.FLOAT);

    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYaw;
    private int lerpSteps;

    public FloatingDebrisEntity(EntityType<? extends FloatingDebrisEntity> type, Level level) {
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

    public static FloatingDebrisEntity create(ServerLevel level, double x, double y, double z, int variant) {
        FloatingDebrisEntity entity = new FloatingDebrisEntity(ModEntities.FLOATING_DEBRIS, level);
        entity.setPos(x, y, z);
        entity.setVariant(variant);
        entity.setBobPhase(level.getRandom().nextFloat() * 6.283f);
        entity.setYRot(level.getRandom().nextFloat() * 360.0f);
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
        return !this.isRemoved();
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        Level level = this.level();

        if (!level.isClientSide && level instanceof ServerLevel sw) {
            if (this.getZ() > 85.0 || this.tickCount > 4800) {
                this.discard();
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
                float nyaw = this.getYRot() + (float) (Mth.wrapDegrees(this.lerpYaw - this.getYRot()) / this.lerpSteps);
                this.lerpSteps--;
                this.setPos(nx, ny, nz);
                this.setYRot(nyaw);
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
        if (this.isInvulnerableTo(source) || this.isRemoved()) {
            return false;
        }
        if (this.level() instanceof ServerLevel sw) {
            Player collector = source.getEntity() instanceof Player p ? p : null;
            breakAndCollect(sw, this.position(), collector);
        }
        return true;
    }

    public List<ItemStack> generateLoot(RandomSource random, boolean sailBoost) {
        List<ItemStack> drops = new ArrayList<>();
        int variant = getVariant();
        switch (variant) {
            case VARIANT_CRATE -> {
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.IRON_NAIL, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.65f) drops.add(new ItemStack(ModItems.PALM_LEAF, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.25f) drops.add(new ItemStack(ModItems.COCONUT, 1));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(Items.GLASS_BOTTLE, 1));
                if (random.nextFloat() < 0.15f) drops.add(new ItemStack(Items.POTATO, 1));
            }
            case VARIANT_BARREL -> {
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 1 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 1 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.VINE_ROPE, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.30f) drops.add(new ItemStack(Items.COD, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(ModItems.SEA_WATER_BOTTLE, 1));
                if (random.nextFloat() < (sailBoost ? 0.28f : 0.16f)) drops.add(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1));
            }
            case VARIANT_DRIFTWOOD -> {
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PALM_LEAF, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.25f) drops.add(new ItemStack(Items.STICK, 2));
            }
            case VARIANT_PLASTIC -> {
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 2 + random.nextInt(3)));
                if (random.nextFloat() < 0.55f) drops.add(new ItemStack(ModItems.VINE_ROPE, 1));
                if (random.nextFloat() < 0.30f) drops.add(new ItemStack(Items.GLASS_BOTTLE, 1));
                if (random.nextFloat() < 0.20f) drops.add(new ItemStack(Items.MELON_SEEDS, 1));
            }
            case VARIANT_SUPPLY_CRATE -> {
                drops.add(new ItemStack(ModItems.RAFT_PLANK, 3 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.IRON_NAIL, 2 + random.nextInt(3)));
                drops.add(new ItemStack(ModItems.PLASTIC_SCRAP, 2));
                if (random.nextFloat() < (sailBoost ? 0.80f : 0.60f)) {
                    drops.add(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1));
                }
                if (random.nextFloat() < 0.45f) drops.add(new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.35f) drops.add(new ItemStack(ModItems.COCONUT, 1 + random.nextInt(2)));
            }
            default -> drops.add(new ItemStack(ModItems.RAFT_PLANK, 2));
        }
        return drops;
    }

    public void breakAndCollect(ServerLevel level, Vec3 dropPos, Player collector) {
        if (this.isRemoved()) return;
        boolean sailBoost = RaftWorldState.get(level).hasActiveSail();
        List<ItemStack> loot = generateLoot(level.getRandom(), sailBoost);

        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.55f, 1.25f);
        level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.3, 0.2, 0.3, 0.05);

        for (ItemStack stack : loot) {
            if (collector != null && collector.getInventory().add(stack.copy())) {
                continue;
            }
            this.spawnAtLocation(stack, 0.25f);
        }
        this.discard();
    }

    public boolean collectIntoInventory(ServerLevel level, Container container) {
        if (this.isRemoved()) return false;
        boolean sailBoost = RaftWorldState.get(level).hasActiveSail();
        List<ItemStack> loot = generateLoot(level.getRandom(), sailBoost);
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
                SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7f, 1.15f);
        level.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.3, 0.2, 0.3, 0.03);
        this.discard();
        return insertedAny;
    }

    public static ItemStack insertIntoInv(Container inv, ItemStack stack) {
        ItemStack copy = stack.copy();
        int size = inv.getContainerSize();
        // First merge into existing stacks
        for (int i = 0; i < size && !copy.isEmpty(); i++) {
            ItemStack slot = inv.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, copy)) {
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
    protected void readAdditionalSaveData(CompoundTag tag) {
        setVariant(tag.getInt("Variant"));
        setHooked(tag.getBoolean("Hooked"));
        setBobPhase(tag.getFloat("BobPhase"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Variant", getVariant());
        tag.putBoolean("Hooked", isHooked());
        tag.putFloat("BobPhase", getBobPhase());
    }
}
