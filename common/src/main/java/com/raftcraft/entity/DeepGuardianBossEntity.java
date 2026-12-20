package com.raftcraft.entity;

import com.raftcraft.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Day 15+ Oil Rig / Ancient Sea Temple Boss: Deep Ocean Titan.
 */
public class DeepGuardianBossEntity extends Monster {
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.raftcraft.deep_guardian_boss"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int surgeCooldown = 100;

    public DeepGuardianBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel sw)) return;

        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            if (surgeCooldown > 0) {
                surgeCooldown--;
            } else if (this.distanceToSqr(target) < 22.0 * 22.0) {
                surgeCooldown = 90;
                performWaterSurge(sw, target);
            }
        }
    }

    private void performWaterSurge(ServerLevel level, LivingEntity target) {
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.0f, 1.1f);
        Vec3 origin = this.position().add(0, 1.2, 0);
        Vec3 dir = target.position().add(0, 1.0, 0).subtract(origin).normalize();

        for (int i = 1; i <= 10; i++) {
            Vec3 p = origin.add(dir.scale(i * 1.4));
            level.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 6, 0.3, 0.3, 0.3, 0.05);
            level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 4, 0.25, 0.25, 0.25, 0.08);
        }

        if (this.distanceToSqr(target) <= 18.0 * 18.0) {
            target.hurt(level.damageSources().mobAttack(this), 6.0f);
            target.push(dir.x * 0.7, 0.35, dir.z * 0.7);
            target.hurtMarked = true;
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        super.dropCustomDeathLoot(level, damageSource, causedByPlayer);
        this.spawnAtLocation(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 3 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(ModItems.IRON_NAIL, 4 + this.random.nextInt(4)));
        this.spawnAtLocation(new ItemStack(ModItems.SHARK_TOOTH, 2));
        this.spawnAtLocation(new ItemStack(ModItems.ABYSSAL_CORE, 1));
        this.spawnAtLocation(new ItemStack(Items.HEART_OF_THE_SEA, 1));
        if (this.random.nextFloat() < 0.4f) {
            this.spawnAtLocation(new ItemStack(Items.TRIDENT, 1));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }
}
