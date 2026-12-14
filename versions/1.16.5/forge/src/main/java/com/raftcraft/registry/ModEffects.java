package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.potion.Effect;
import net.minecraft.potion.EffectType;
import net.minecraft.util.ResourceLocation;

import java.util.function.BiConsumer;

public final class ModEffects {
    public static final ResourceLocation DEHYDRATION_ID = Constants.id("dehydration");
    public static Effect DEHYDRATION_EFFECT;

    private ModEffects() {}

    public static void register(BiConsumer<ResourceLocation, Effect> registrar) {
        DEHYDRATION_EFFECT = new DehydrationMobEffect();
        registrar.accept(DEHYDRATION_ID, DEHYDRATION_EFFECT);
    }

    public static Effect dehydrationHolder() {
        return DEHYDRATION_EFFECT;
    }

    public static class DehydrationMobEffect extends Effect {
        public DehydrationMobEffect() {
            super(EffectType.HARMFUL, 0xC2B280);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            int interval = Math.max(15, 40 >> amplifier);
            return duration % interval == 0;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof ServerPlayerEntity) {
                ServerPlayerEntity player = (ServerPlayerEntity) entity;
                if (!player.isCreative() && !player.isSpectator()) {
                    ThirstData.addThirst(player, -1);
                }
            }
        }
    }
}
