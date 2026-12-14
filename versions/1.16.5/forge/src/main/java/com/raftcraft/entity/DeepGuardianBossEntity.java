package com.raftcraft.entity;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.registry.ModItems;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.server.ServerBossInfo;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.BossInfo;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.LookAtGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.LookRandomlyGoal;
import net.minecraft.entity.ai.goal.WaterAvoidingRandomWalkingGoal;
import net.minecraft.entity.ai.goal.HurtByTargetGoal;
import net.minecraft.entity.ai.goal.NearestAttackableTargetGoal;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;

/**
 * Day 15+ Oil Rig / Ancient Sea Temple Boss: Deep Ocean Titan.
 */
public class DeepGuardianBossEntity extends MonsterEntity {
    private final ServerBossInfo bossBar = new ServerBossInfo(
            new TranslationTextComponent("entity.raftcraft.deep_guardian_boss"),
            BossInfo.Color.BLUE,
            BossInfo.Overlay.NOTCHED_10
    );

    private int surgeCooldown = 100;

    public DeepGuardianBossEntity(EntityType<? extends MonsterEntity> type, World level) {
        super(type, level);
        this.xpReward = 100;
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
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
        this.goalSelector.addGoal(5, new WaterAvoidingRandomWalkingGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtGoal(this, PlayerEntity.class, 16.0f));
        this.goalSelector.addGoal(7, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossBar.setPercent(this.getHealth() / this.getMaxHealth());

        if (!(this.level instanceof ServerWorld)) return;
        ServerWorld sw = (ServerWorld) this.level;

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

    private void performWaterSurge(ServerWorld level, LivingEntity target) {
        level.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 1.0f, 1.1f);
        Vector3d origin = this.position().add(0, 1.2, 0);
        Vector3d dir = target.position().add(0, 1.0, 0).subtract(origin).normalize();

        for (int i = 1; i <= 10; i++) {
            Vector3d p = origin.add(dir.scale(i * 1.4));
            level.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 6, 0.3, 0.3, 0.3, 0.05);
            level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 4, 0.25, 0.25, 0.25, 0.08);
        }

        if (this.distanceToSqr(target) <= 18.0 * 18.0) {
            target.hurt(DamageSource.mobAttack(this), 6.0f);
            target.push(dir.x * 0.7, 0.35, dir.z * 0.7);
            target.hurtMarked = true;
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayerEntity player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayerEntity player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource damageSource, int looting, boolean causedByPlayer) {
        super.dropCustomDeathLoot(damageSource, looting, causedByPlayer);
        this.spawnAtLocation(new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 3 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(ModItems.IRON_NAIL, 4 + this.random.nextInt(4)));
        this.spawnAtLocation(new ItemStack(ModItems.SHARK_TOOTH, 2));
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
