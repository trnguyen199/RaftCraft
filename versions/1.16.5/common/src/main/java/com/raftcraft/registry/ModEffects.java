package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiConsumer;

public final class ModEffects {
    public static final ResourceKey<MobEffect> DEHYDRATION_KEY =
            ResourceKey.create(Registries.MOB_EFFECT, Constants.id("dehydration"));
    public static MobEffect DEHYDRATION_EFFECT;

    private ModEffects() {}

    public static void register(BiConsumer<ResourceLocation, MobEffect> registrar) {
        DEHYDRATION_EFFECT = new DehydrationMobEffect();
        registrar.accept(DEHYDRATION_KEY.location(), DEHYDRATION_EFFECT);
    }

    public static Holder<MobEffect> dehydrationHolder() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(DEHYDRATION_EFFECT);
    }

    public static class DehydrationMobEffect extends MobEffect {
        public DehydrationMobEffect() {
            super(MobEffectCategory.HARMFUL, 0xC2B280);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            int interval = Math.max(15, 40 >> amplifier);
            return duration % interval == 0;
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            if (entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
                ThirstData.addThirst(player, -1);
            }
            return true;
        }
    }
}
