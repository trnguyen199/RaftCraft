package com.raftcraft.entity;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.controller.BodyController;
import net.minecraft.entity.passive.WaterMobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;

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
public class SharkEntity extends WaterMobEntity {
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

    private static final DataParameter<Integer> AI_STATE =
            EntityDataManager.defineId(SharkEntity.class, DataSerializers.INT);
    private static final DataParameter<Integer> BITE_ANIM =
            EntityDataManager.defineId(SharkEntity.class, DataSerializers.INT);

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

    public SharkEntity(EntityType<? extends WaterMobEntity> type, World level) {
        super(type, level);
        this.circleAngle = this.random.nextDouble() * Math.PI * 2.0;
        this.circleRadius = 15.0 + this.random.nextDouble() * 6.0;
        this.setNoGravity(true);
    }

    @Override
    protected BodyController createBodyControl() {
        return new BodyController(this) {
            @Override
            public void clientTick() {
                SharkEntity.this.yBodyRot = SharkEntity.this.yRot;
                SharkEntity.this.yHeadRot = SharkEntity.this.yRot;
            }
        };
    }

    @Override
    public void travel(Vector3d travelVector) {
        if (this.isInWater() || this.getY() <= 63.0) {
            if (this.isEffectiveAi()) {
                this.move(MoverType.SELF, this.getDeltaMovement());
            }
            this.calculateEntityAnimation(this, false);
        } else {
            super.travel(travelVector);
        }
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MobEntity.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45.0)
                .add(Attributes.ATTACK_DAMAGE, PLAYER_BITE_DAMAGE)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(AI_STATE, STATE_CIRCLING);
        this.entityData.define(BITE_ANIM, 0);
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
        if (this.level.isClientSide) {
            this.yBodyRot = this.yRot;
            this.yHeadRot = this.yRot;
        }
        if (getBiteAnim() > 0) {
            setBiteAnim(getBiteAnim() - 1);
        }
        if (this.level.isClientSide && this.tickCount % 3 == 0 && this.getY() > 60.5) {
            this.level.addParticle(ParticleTypes.SPLASH,
                    this.getX(), 62.95, this.getZ(), 0.0, 0.03, 0.0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level instanceof ServerWorld)) return;
        ServerWorld sw = (ServerWorld) this.level;

        if (attackCooldown > 0) attackCooldown--;

        int state = getAiState();
        if (state == STATE_RECOVERING) {
            this.setDeltaMovement(Vector3d.ZERO);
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
                this.moveTo(
                        0.5 + Math.cos(reAngle) * 32.0,
                        61.65,
                        0.5 + Math.sin(reAngle) * 32.0,
                        this.yRot,
                        0.0f
                );
                this.setDeltaMovement(Vector3d.ZERO);
                this.biteCooldown = nextRandomBiteCooldown();
                setAiState(STATE_CIRCLING);
                notifyNearbyPlayers(sw, new TranslationTextComponent("message.raftcraft.shark_returned"));
            }
            return;
        }

        if (state == STATE_RETREATING_HEAL) {
            retreatTicks++;
            Vector3d retreatTarget = new Vector3d(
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
                this.setDeltaMovement(Vector3d.ZERO);
                this.moveTo(
                        0.5 + fleeDirX * 72.0,
                        44.0,
                        0.5 + fleeDirZ * 72.0,
                        this.yRot,
                        0.0f
                );
            }
            return;
        }

        if (state == STATE_FLEEING) {
            fleeTicks--;
            Vector3d away = new Vector3d(this.getX() - 0.5, 0, this.getZ() - 0.5);
            if (away.lengthSqr() < 1.0) away = new Vector3d(1, 0, 0);
            Vector3d fleeTarget = away.normalize().scale(32.0).add(0.5, 61.65, 0.5);
            swimToward(fleeTarget, 0.40, 10.0f);
            if (fleeTicks <= 0) {
                setAiState(STATE_CIRCLING);
            }
            return;
        }

        // Update gradual underwater scent for every player & pick hunted swimmer
        PlayerEntity swimmer = updateScentAndPickTarget(sw);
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
                swimmer.hurt(DamageSource.mobAttack(this), PLAYER_BITE_DAMAGE);
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.EVOKER_FANGS_ATTACK, SoundCategory.HOSTILE, 1.0f, 0.75f);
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
            swimToward(new Vector3d(tx, 61.65, tz), 0.21, 5.5f);

            if (biteCooldown > 0) {
                biteCooldown--;
            } else {
                BlockPos edge = findUnreinforcedRaftEdge(sw);
                if (edge != null) {
                    targetRaftBlock = edge;
                    bitingPrepTicks = 0;
                    setAiState(STATE_CHARGING_RAFT);
                    notifyNearbyPlayers(sw, new TranslationTextComponent("message.raftcraft.shark_charging"));
                    sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 1.0f, 0.65f);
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
            Vector3d approach = Vector3d.atCenterOf(targetRaftBlock).add(0, -0.35, 0);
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
            Vector3d bitePos = Vector3d.atCenterOf(targetRaftBlock);
            turnSmoothlyToward(bitePos.x - this.getX(), bitePos.z - this.getZ(), 8.0f);
            this.setDeltaMovement(this.getDeltaMovement().scale(0.70));
            this.hasImpulse = true;

            bitingPrepTicks++;
            if (bitingPrepTicks == 1) {
                setBiteAnim(16);
                sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                        SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundCategory.HOSTILE, 0.9f, 0.85f);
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

    private void executeRaftBite(ServerWorld sw, BlockPos pos, Vector3d bitePos) {
        RaftWorldState state = RaftWorldState.get(sw);
        int hits = state.incrementRaftBite(pos);
        setBiteAnim(18);
        sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                SoundEvents.EVOKER_FANGS_ATTACK, SoundCategory.HOSTILE, 1.0f, 0.7f);
        sw.sendParticles(ParticleTypes.SPLASH, bitePos.x, 63.0, bitePos.z, 16, 0.45, 0.25, 0.45, 0.1);

        if (hits < 3) {
            int crackStage = hits == 1 ? 3 : 6;
            sw.destroyBlockProgress(pos.hashCode(), pos, crackStage);
            notifyNearbyPlayers(sw, new TranslationTextComponent("message.raftcraft.shark_cracked_raft", hits, 3));
        } else {
            sw.destroyBlockProgress(pos.hashCode(), pos, -1);
            BlockPos above = pos.above();
            if (!sw.isEmptyBlock(above) && !sw.getBlockState(above).is(Blocks.WATER)) {
                sw.removeBlockEntity(above);
                sw.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
                state.removeRaftBlock(above);
            }
            sw.removeBlockEntity(pos);
            sw.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            state.removeRaftBlock(pos);
            sw.playSound(null, bitePos.x, bitePos.y, bitePos.z,
                    SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.HOSTILE, 1.0f, 0.7f);
            notifyNearbyPlayers(sw, new TranslationTextComponent("message.raftcraft.shark_bit_raft"));
        }
    }

    private int nextRandomBiteCooldown() {
        return 4800 + this.random.nextInt(3600);
    }

    private PlayerEntity updateScentAndPickTarget(ServerWorld level) {
        PlayerEntity bestTarget = null;
        double bestDistSq = Double.MAX_VALUE;

        for (ServerPlayerEntity p : level.players()) {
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
                        p.displayClientMessage(new TranslationTextComponent("message.raftcraft.shark_scent_far"), true);
                        level.playSound(null, p.getX(), p.getY(), p.getZ(),
                                SoundEvents.ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 0.6f, 1.4f);
                    } else if (detectedNear && prev == NEAR_SCENT_TICKS - 1) {
                        p.displayClientMessage(new TranslationTextComponent("message.raftcraft.shark_scent_near"), true);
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

    private void swimToward(Vector3d target, double speed, float maxTurnDeg) {
        Vector3d dir = target.subtract(this.position());
        double horizDist = Math.hypot(dir.x, dir.z);
        if (horizDist > 0.08 || Math.abs(dir.y) > 0.08) {
            double desiredVx = horizDist > 0.01 ? (dir.x / horizDist) * speed : 0.0;
            double desiredVz = horizDist > 0.01 ? (dir.z / horizDist) * speed : 0.0;
            double desiredVy = MathHelper.clamp((target.y - this.getY()) * 0.16, -speed * 0.35, speed * 0.35);

            Vector3d current = this.getDeltaMovement();
            Vector3d nextVel = new Vector3d(
                    MathHelper.lerp(0.20, current.x, desiredVx),
                    MathHelper.lerp(0.20, current.y, desiredVy),
                    MathHelper.lerp(0.20, current.z, desiredVz)
            );
            this.setDeltaMovement(nextVel);
            this.hasImpulse = true;

            if ((nextVel.x * nextVel.x + nextVel.z * nextVel.z) > 1.0E-4) {
                turnSmoothlyToward(nextVel.x, nextVel.z, maxTurnDeg);
            }
        }
    }

    private void turnSmoothlyToward(double dx, double dz, float maxTurnDeg) {
        float targetYaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float currentYaw = this.yRot;
        float delta = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float clamped = MathHelper.clamp(delta, -maxTurnDeg, maxTurnDeg);
        float newYaw = currentYaw + clamped;
        this.yRot = newYaw;
        this.yBodyRot = newYaw;
        this.yHeadRot = newYaw;
    }

    private BlockPos findUnreinforcedRaftEdge(ServerWorld level) {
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

    private boolean isVulnerableRaftBlock(ServerWorld level, BlockPos pos) {
        BlockState bs = level.getBlockState(pos);
        return bs.is(ModBlocks.RAFT_PLANK) || bs.is(ModBlocks.COLLECTION_NET);
    }

    private boolean hasAdjacentWater(ServerWorld level, BlockPos pos) {
        return level.getBlockState(pos.north()).is(Blocks.WATER)
                || level.getBlockState(pos.south()).is(Blocks.WATER)
                || level.getBlockState(pos.east()).is(Blocks.WATER)
                || level.getBlockState(pos.west()).is(Blocks.WATER);
    }

    private void notifyNearbyPlayers(ServerWorld level, ITextComponent msg) {
        for (ServerPlayerEntity p : level.players()) {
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
    public boolean hurt(DamageSource source, float amount) {
        if (getAiState() == STATE_RECOVERING) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) this.level;
            if (this.isAlive() && this.getHealth() <= RETREAT_HEALTH_THRESHOLD
                    && getAiState() != STATE_RETREATING_HEAL) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                chasedPlayerId = null;
                retreatTicks = 0;
                Vector3d away = new Vector3d(this.getX() - 0.5, 0.0, this.getZ() - 0.5);
                if (away.lengthSqr() < 1.0) {
                    away = new Vector3d(1.0, 0.0, 0.0);
                } else {
                    away = away.normalize();
                }
                fleeDirX = away.x;
                fleeDirZ = away.z;
                setAiState(STATE_RETREATING_HEAL);
                biteCooldown = nextRandomBiteCooldown();
                sw.sendParticles(ParticleTypes.SPLASH, this.getX(), 62.8, this.getZ(), 20, 0.6, 0.3, 0.6, 0.12);
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.DOLPHIN_SPLASH, SoundCategory.HOSTILE, 1.0f, 0.7f);
                notifyNearbyPlayers(sw, new TranslationTextComponent("message.raftcraft.shark_retreated"));
                return true;
            }

            if (getAiState() == STATE_CHARGING_RAFT || getAiState() == STATE_BITING_RAFT) {
                targetRaftBlock = null;
                bitingPrepTicks = 0;
                setAiState(STATE_FLEEING);
                fleeTicks = 120;
                biteCooldown = nextRandomBiteCooldown();
                if (source.getEntity() instanceof ServerPlayerEntity) {
                    ServerPlayerEntity player = (ServerPlayerEntity) source.getEntity();
                    player.displayClientMessage(new TranslationTextComponent("message.raftcraft.shark_chased_off"), true);
                }
            } else if (getAiState() == STATE_CHASING_PLAYER && amount >= 6.0f) {
                fleeTicks = 60;
                setAiState(STATE_FLEEING);
            }
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource damageSource, int looting, boolean causedByPlayer) {
        super.dropCustomDeathLoot(damageSource, looting, causedByPlayer);
        this.spawnAtLocation(new ItemStack(ModItems.RAW_SHARK_MEAT, 2 + this.random.nextInt(2)));
        this.spawnAtLocation(new ItemStack(ModItems.SHARK_TOOTH, 1 + this.random.nextInt(2)));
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
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BiteCooldown", biteCooldown);
        tag.putDouble("CircleAngle", circleAngle);
        tag.putInt("SharkAiState", getAiState());
        tag.putInt("RetreatTicks", retreatTicks);
        tag.putInt("RecoveryTicks", recoveryTicks);
        tag.putDouble("FleeDirX", fleeDirX);
        tag.putDouble("FleeDirZ", fleeDirZ);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BiteCooldown")) biteCooldown = tag.getInt("BiteCooldown");
        if (tag.contains("CircleAngle")) circleAngle = tag.getDouble("CircleAngle");
        if (tag.contains("SharkAiState")) setAiState(tag.getInt("SharkAiState"));
        if (tag.contains("RetreatTicks")) retreatTicks = tag.getInt("RetreatTicks");
        if (tag.contains("RecoveryTicks")) recoveryTicks = tag.getInt("RecoveryTicks");
        if (tag.contains("FleeDirX")) fleeDirX = tag.getDouble("FleeDirX");
        if (tag.contains("FleeDirZ")) fleeDirZ = tag.getDouble("FleeDirZ");
        if (getAiState() == STATE_RECOVERING) {
            this.setInvisible(true);
            this.setSilent(true);
        }
    }
}
