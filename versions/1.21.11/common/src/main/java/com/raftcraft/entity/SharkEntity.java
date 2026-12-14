package com.raftcraft.entity;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fierce Ocean Shark predator:
 * - Circles the raft at R = 14..22 blocks.
 * - Randomly & infrequently charges unreinforced raft edges (4-7 min cooldown):
 *   takes 3 shark bites to shatter 1 plank (and destroys any block sitting on it).
 * - Bites swimming players for 10.0 damage (2 bites = 20 HP kill).
 * - Scent detection: detects swimmers within 10 blocks gradually (~1.5s),
 *   or from afar after staying in water ~25 seconds (500 ticks).
 */
public class SharkEntity extends WaterAnimal {
    public static final int STATE_CIRCLING = 0;
    public static final int STATE_CHARGING_RAFT = 1;
    public static final int STATE_BITING_RAFT = 2;
    public static final int STATE_FLEEING = 3;
    public static final int STATE_CHASING_PLAYER = 4;
    public static final int STATE_RETREATING_HEAL = 5;
    public static final int STATE_RECOVERING = 6;

    private static final double NEAR_SCENT_RADIUS = 10.0;
    private static final int NEAR_SCENT_TICKS = 35;      // ~1.75s gradual scent within 10 blocks
    private static final int FAR_SCENT_TICKS = 500;      // 25s underwater scent detection from afar
    private static final float PLAYER_BITE_DAMAGE = 10.0f; // 2 bites = 20 HP kill
    private static final float RETREAT_HEALTH_THRESHOLD = 16.0f; // Flees & hides to heal below ~35% HP

    private static final EntityDataAccessor<Integer> AI_STATE =
            SynchedEntityData.defineId(SharkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BITE_ANIM =
            SynchedEntityData.defineId(SharkEntity.class, EntityDataSerializers.INT);

    private double circleAngle = 0.0;
    private double circleRadius = 17.0;
    private int biteCooldown = 3600; // Initial 3 min grace, then random 4-7 min (4800..8400)
    private BlockPos targetRaftBlock = null;
    private int bitingPrepTicks = 0;
    private int fleeTicks = 0;
    private int retreatTicks = 0;
    private int recoveryTicks = 0;
    private double fleeDirX = 1.0;
    private double fleeDirZ = 0.0;
    private int attackCooldown = 0;
    private UUID chasedPlayerId = null;

    private final Map<UUID, Integer> underwaterScentTicks = new HashMap<>();

    public SharkEntity(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
        this.circleAngle = this.random.nextDouble() * Math.PI * 2.0;
        this.circleRadius = 15.0 + this.random.nextDouble() * 6.0;
        this.setNoGravity(true);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                SharkEntity.this.yBodyRot = SharkEntity.this.getYRot();
                SharkEntity.this.yHeadRot = SharkEntity.this.getYRot();
            }
        };
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isInWater() || this.getY() <= 63.0) {
            if (this.isEffectiveAi()) {
                this.move(MoverType.SELF, this.getDeltaMovement());
            }
            this.calculateEntityAnimation(false);
        } else {
            super.travel(travelVector);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45.0)
                .add(Attributes.ATTACK_DAMAGE, PLAYER_BITE_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AI_STATE, STATE_CIRCLING);
        builder.define(BITE_ANIM, 0);
    }

    public int getAiState() {
        return this.entityData.get(AI_STATE);
    }

    public void setAiState(int state) {
        this.entityData.set(AI_STATE, state);
    }

    public int getBiteAnim() {
        return this.entityData.get(BITE_ANIM);
    }

    public void setBiteAnim(int ticks) {
        this.entityData.set(BITE_ANIM, ticks);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
        }
        if (getBiteAnim() > 0) {
            setBiteAnim(getBiteAnim() - 1);
        }
        if (this.level().isClientSide() && this.tickCount % 3 == 0 && this.getY() > 60.5) {
            this.level().addParticle(ParticleTypes.SPLASH,
                    this.getX(), 62.95, this.getZ(), 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel sw) {
        super.customServerAiStep(sw);

        if (attackCooldown > 0) attackCooldown--;

        int state = getAiState();
        if (state == STATE_RECOVERING) {
            this.setDeltaMovement(Vec3.ZERO);
            if (!this.isInvisible()) this.setInvisible(true);
            if (!this.isSilent()) this.setSilent(true);
            recoveryTicks--;
            if (recoveryTicks % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(2.0f);
            }
            if (recoveryTicks <= 0) {
                this.setHealth(this.getMaxHealth());
                this.setInvisible(false);
                this.setSilent(false);
                double reAngle = this.random.nextDouble() * Math.PI * 2.0;
                this.snapTo(
                        0.5 + Math.cos(reAngle) * 32.0,
                        61.65,
                        0.5 + Math.sin(reAngle) * 32.0,
                        this.getYRot(),
                        0.0f
                );
                this.setDeltaMovement(Vec3.ZERO);
                this.biteCooldown = nextRandomBiteCooldown();
                setAiState(STATE_CIRCLING);
                notifyNearbyPlayers(sw, Component.translatable("message.raftcraft.shark_returned"));
            }
            return;
        }

        if (state == STATE_RETREATING_HEAL) {
            retreatTicks++;
            Vec3 retreatTarget = new Vec3(
                    0.5 + fleeDirX * 48.0,
                    55.5,
                    0.5 + fleeDirZ * 48.0
            );
            swimToward(retreatTarget, 0.52, 12.0f);
            double distSqFromCenter = Math.pow(this.getX() - 0.5, 2) + Math.pow(this.getZ() - 0.5, 2);
            if (retreatTicks >= 70 || distSqFromCenter >= 38.0 * 38.0) {
                // Vanish deep underwater for 45-70s while regenerating
                setAiState(STATE_RECOVERING);
                recoveryTicks = 900 + this.random.nextInt(500);
                this.setInvisible(true);
                this.setSilent(true);
                this.setDeltaMovement(Vec3.ZERO);
                this.snapTo(
                        0.5 + fleeDirX * 72.0,
                        44.0,
                        0.5 + fleeDirZ * 72.0,
                        this.getYRot(),
                        0.0f
                );
            }
            return;
        }

        if (state == STATE_FLEEING) {
            fleeTicks--;
            Vec3 away = new Vec3(this.getX() - 0.5, 0, this.getZ() - 0.5);
            if (away.lengthSqr() < 1.0) away = new Vec3(1, 0, 0);
            Vec3 fleeTarget = away.normalize().scale(32.0).add(0.5, 61.65, 0.5);
            swimToward(fleeTarget, 0.40, 10.0f);
            if (fleeTicks <= 0) {
                setAiState(STATE_CIRCLING);
            }
            return;
        }

        // Update gradual underwater scent for every player & pick hunted swimmer
        Player swimmer = updateScentAndPickTarget(sw);
        if (swimmer != null) {
            if (state == STATE_BITING_RAFT || state == STATE_CHARGING_RAFT) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
            }
            setAiState(STATE_CHASING_PLAYER);
            swimToward(swimmer.position().add(0, 0.25, 0), 0.36, 10.5f);
            if (this.distanceToSqr(swimmer) < 5.8 && attackCooldown <= 0) {
                attackCooldown = 30;
                setBiteAnim(16);
                swimmer.hurtServer(sw, sw.damageSources().mobAttack(this), PLAYER_BITE_DAMAGE);
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.0f, 0.75f);
                sw.sendParticles(ParticleTypes.SPLASH, swimmer.getX(), swimmer.getY() + 0.5, swimmer.getZ(), 14, 0.4, 0.3, 0.4, 0.1);
            }
            return;
        } else if (state == STATE_CHASING_PLAYER) {
            chasedPlayerId = null;
            setAiState(STATE_CIRCLING);
        }

        if (state == STATE_CIRCLING) {
            // Look ahead along polar orbit around raft origin (0.5, 0.5) so orbit stays silky-smooth
            double currentPolar = Math.atan2(this.getZ() - 0.5, this.getX() - 0.5);
            circleAngle = currentPolar + 0.30;
            double tx = 0.5 + Math.cos(circleAngle) * circleRadius;
            double tz = 0.5 + Math.sin(circleAngle) * circleRadius;
            swimToward(new Vec3(tx, 61.65, tz), 0.21, 5.5f);

            if (biteCooldown > 0) {
                biteCooldown--;
            } else {
                BlockPos edge = findUnreinforcedRaftEdge(sw);
                if (edge != null) {
                    targetRaftBlock = edge;
                    bitingPrepTicks = 0;
                    setAiState(STATE_CHARGING_RAFT);
                    notifyNearbyPlayers(sw, Component.translatable("message.raftcraft.shark_charging"));
                    sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.0f, 0.65f);
                } else {
                    biteCooldown = 1600 + this.random.nextInt(1200);
                }
            }
        } else if (state == STATE_CHARGING_RAFT) {
            if (targetRaftBlock == null || !isVulnerableRaftBlock(sw, targetRaftBlock)) {
                targetRaftBlock = null;
                setAiState(STATE_CIRCLING);
                biteCooldown = nextRandomBiteCooldown();
                return;
            }
            Vec3 approach = Vec3.atCenterOf(targetRaftBlock).add(0, -0.35, 0);
            swimToward(approach, 0.34, 9.0f);
            if (this.position().distanceToSqr(approach) <= 7.8) {
                setAiState(STATE_BITING_RAFT);
                bitingPrepTicks = 0;
            }
        } else if (state == STATE_BITING_RAFT) {
            if (targetRaftBlock == null || !isVulnerableRaftBlock(sw, targetRaftBlock)) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                setAiState(STATE_CIRCLING);
                biteCooldown = nextRandomBiteCooldown();
                return;
            }
            Vec3 bitePos = Vec3.atCenterOf(targetRaftBlock);
            turnSmoothlyToward(bitePos.x - this.getX(), bitePos.z - this.getZ(), 8.0f);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.70));
            this.needsSync = true;

            bitingPrepTicks++;
            if (bitingPrepTicks == 1) {
                setBiteAnim(16);
                sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                        SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.9f, 0.85f);
            }

            // Give the player a ~2.5s window (50 ticks) to stab the shark before the bite lands
            if (bitingPrepTicks >= 50) {
                executeRaftBite(sw, targetRaftBlock, bitePos);
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                biteCooldown = nextRandomBiteCooldown();
                setAiState(STATE_CIRCLING);
            }
        }
    }

    private void executeRaftBite(ServerLevel sw, BlockPos pos, Vec3 bitePos) {
        RaftWorldState state = RaftWorldState.get(sw);
        int hits = state.incrementRaftBite(pos);
        setBiteAnim(18);
        sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.0f, 0.7f);
        sw.sendParticles(ParticleTypes.SPLASH, bitePos.x, 63.0, bitePos.z, 16, 0.45, 0.25, 0.45, 0.1);

        if (hits < 3) {
            int crackStage = hits == 1 ? 3 : 6;
            sw.destroyBlockProgress(pos.hashCode(), pos, crackStage);
            notifyNearbyPlayers(sw, Component.translatable("message.raftcraft.shark_cracked_raft", hits, 3));
        } else {
            sw.destroyBlockProgress(pos.hashCode(), pos, -1);
            BlockPos above = pos.above();
            if (!sw.getBlockState(above).isAir() && !sw.getBlockState(above).is(Blocks.WATER)) {
                sw.removeBlockEntity(above);
                sw.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                state.removeRaftBlock(above);
            }
            sw.removeBlockEntity(pos);
            sw.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            state.removeRaftBlock(pos);
            sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                    SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.0f, 0.7f);
            notifyNearbyPlayers(sw, Component.translatable("message.raftcraft.shark_bit_raft"));
        }
    }

    private int nextRandomBiteCooldown() {
        return 4800 + this.random.nextInt(3600);
    }

    private Player updateScentAndPickTarget(ServerLevel level) {
        Player bestTarget = null;
        double bestDistSq = Double.MAX_VALUE;

        for (ServerPlayer p : level.players()) {
            UUID id = p.getUUID();
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) {
                underwaterScentTicks.remove(id);
                continue;
            }

            boolean inWater = p.isInWater() && p.getY() < 63.3;
            int prev = underwaterScentTicks.getOrDefault(id, 0);

            if (inWater) {
                int next = prev + 1;
                underwaterScentTicks.put(id, next);
                double dSq = this.distanceToSqr(p);
                boolean withinNearRadius = dSq <= (NEAR_SCENT_RADIUS * NEAR_SCENT_RADIUS);

                boolean detectedNear = withinNearRadius && next >= NEAR_SCENT_TICKS;
                boolean detectedFar = !withinNearRadius && next >= FAR_SCENT_TICKS;

                if (detectedNear || detectedFar || id.equals(chasedPlayerId)) {
                    if (detectedFar && prev == FAR_SCENT_TICKS - 1) {
                        p.displayClientMessage(Component.translatable("message.raftcraft.shark_scent_far"), true);
                        level.playSound(null, p.getX(), p.getY(), p.getZ(),
                                SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.6f, 1.4f);
                    } else if (detectedNear && prev == NEAR_SCENT_TICKS - 1) {
                        p.displayClientMessage(Component.translatable("message.raftcraft.shark_scent_near"), true);
                    }
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq;
                        bestTarget = p;
                    }
                }
            } else {
                if (prev > 0) {
                    int decayed = Math.max(0, prev - 4);
                    if (decayed == 0) {
                        underwaterScentTicks.remove(id);
                    } else {
                        underwaterScentTicks.put(id, decayed);
                    }
                }
                if (id.equals(chasedPlayerId) && prev == 0) {
                    chasedPlayerId = null;
                }
            }
        }

        if (bestTarget != null) {
            chasedPlayerId = bestTarget.getUUID();
        }
        return bestTarget;
    }

    private void swimToward(Vec3 target, double speed, float maxTurnDeg) {
        Vec3 dir = target.subtract(this.position());
        double horizDist = Math.hypot(dir.x, dir.z);
        if (horizDist > 0.08 || Math.abs(dir.y) > 0.08) {
            double desiredVx = horizDist > 0.01 ? (dir.x / horizDist) * speed : 0.0;
            double desiredVz = horizDist > 0.01 ? (dir.z / horizDist) * speed : 0.0;
            double desiredVy = Mth.clamp((target.y - this.getY()) * 0.16, -speed * 0.35, speed * 0.35);

            Vec3 current = this.getDeltaMovement();
            Vec3 nextVel = new Vec3(
                    Mth.lerp(0.20, current.x, desiredVx),
                    Mth.lerp(0.20, current.y, desiredVy),
                    Mth.lerp(0.20, current.z, desiredVz)
            );
            this.setDeltaMovement(nextVel);
            this.needsSync = true;

            if (nextVel.horizontalDistanceSqr() > 1.0E-4) {
                turnSmoothlyToward(nextVel.x, nextVel.z, maxTurnDeg);
            }
        }
    }

    private void turnSmoothlyToward(double dx, double dz, float maxTurnDeg) {
        float targetYaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float currentYaw = this.getYRot();
        float delta = Mth.wrapDegrees(targetYaw - currentYaw);
        float clamped = Mth.clamp(delta, -maxTurnDeg, maxTurnDeg);
        float newYaw = currentYaw + clamped;
        this.setYRot(newYaw);
        this.yBodyRot = newYaw;
        this.yHeadRot = newYaw;
    }

    private BlockPos findUnreinforcedRaftEdge(ServerLevel level) {
        RaftWorldState state = RaftWorldState.get(level);
        List<BlockPos> edges = new ArrayList<>();
        for (BlockPos pos : state.getRaftBlocks()) {
            if (isVulnerableRaftBlock(level, pos) && hasAdjacentWater(level, pos)) {
                edges.add(pos);
            }
        }
        if (edges.isEmpty()) return null;
        return edges.get(this.random.nextInt(edges.size()));
    }

    private boolean isVulnerableRaftBlock(ServerLevel level, BlockPos pos) {
        BlockState bs = level.getBlockState(pos);
        return bs.is(ModBlocks.RAFT_PLANK) || bs.is(ModBlocks.COLLECTION_NET);
    }

    private boolean hasAdjacentWater(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.north()).is(Blocks.WATER)
                || level.getBlockState(pos.south()).is(Blocks.WATER)
                || level.getBlockState(pos.east()).is(Blocks.WATER)
                || level.getBlockState(pos.west()).is(Blocks.WATER);
    }

    private void notifyNearbyPlayers(ServerLevel level, Component msg) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(0.5, 63.0, 0.5) < 64.0 * 64.0) {
                p.displayClientMessage(msg, true);
            }
        }
    }

    @Override
    public boolean isPushable() {
        return getAiState() != STATE_RECOVERING;
    }

    @Override
    public boolean hurtServer(ServerLevel sw, DamageSource source, float amount) {
        if (getAiState() == STATE_RECOVERING) {
            return false;
        }
        boolean hurt = super.hurtServer(sw, source, amount);
        if (hurt) {
            if (this.isAlive() && this.getHealth() <= RETREAT_HEALTH_THRESHOLD
                    && getAiState() != STATE_RETREATING_HEAL) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                chasedPlayerId = null;
                retreatTicks = 0;
                Vec3 away = new Vec3(this.getX() - 0.5, 0.0, this.getZ() - 0.5);
                if (away.lengthSqr() < 1.0) {
                    away = new Vec3(1.0, 0.0, 0.0);
                } else {
                    away = away.normalize();
                }
                fleeDirX = away.x;
                fleeDirZ = away.z;
                setAiState(STATE_RETREATING_HEAL);
                biteCooldown = nextRandomBiteCooldown();
                sw.sendParticles(ParticleTypes.SPLASH, this.getX(), 62.8, this.getZ(), 20, 0.6, 0.3, 0.6, 0.12);
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.DOLPHIN_SPLASH, SoundSource.HOSTILE, 1.0f, 0.7f);
                notifyNearbyPlayers(sw, Component.translatable("message.raftcraft.shark_retreated"));
                return true;
            }

            if (getAiState() == STATE_CHARGING_RAFT || getAiState() == STATE_BITING_RAFT) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                setAiState(STATE_FLEEING);
                fleeTicks = 120;
                biteCooldown = nextRandomBiteCooldown();
                if (source.getEntity() instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.translatable("message.raftcraft.shark_chased_off"), true);
                }
            } else if (getAiState() == STATE_CHASING_PLAYER && amount >= 6.0f) {
                fleeTicks = 60;
                setAiState(STATE_FLEEING);
            }
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        super.dropCustomDeathLoot(level, damageSource, causedByPlayer);
        this.spawnAtLocation(level, new ItemStack(ModItems.RAW_SHARK_MEAT, 2 + this.random.nextInt(2)));
        this.spawnAtLocation(level, new ItemStack(ModItems.SHARK_TOOTH, 1 + this.random.nextInt(2)));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DOLPHIN_DEATH;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("BiteCooldown", biteCooldown);
        output.putDouble("CircleAngle", circleAngle);
        output.putInt("SharkAiState", getAiState());
        output.putInt("RetreatTicks", retreatTicks);
        output.putInt("RecoveryTicks", recoveryTicks);
        output.putDouble("FleeDirX", fleeDirX);
        output.putDouble("FleeDirZ", fleeDirZ);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        biteCooldown = input.getIntOr("BiteCooldown", biteCooldown);
        circleAngle = input.getDoubleOr("CircleAngle", circleAngle);
        setAiState(input.getIntOr("SharkAiState", STATE_CIRCLING));
        retreatTicks = input.getIntOr("RetreatTicks", retreatTicks);
        recoveryTicks = input.getIntOr("RecoveryTicks", recoveryTicks);
        fleeDirX = input.getDoubleOr("FleeDirX", fleeDirX);
        fleeDirZ = input.getDoubleOr("FleeDirZ", fleeDirZ);
        if (getAiState() == STATE_RECOVERING) {
            this.setInvisible(true);
            this.setSilent(true);
        }
    }
}
