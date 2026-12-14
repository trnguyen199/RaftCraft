package com.raftcraft.item;

import com.raftcraft.registry.ModEffects;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class DrinkableBottleItem extends Item {
    private final boolean purified;
    private final int thirstRestore;

    public DrinkableBottleItem(boolean purified, int thirstRestore, Properties properties) {
        super(properties);
        this.purified = purified;
        this.thirstRestore = thirstRestore;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        Player player = user instanceof Player p ? p : null;
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.7f, 1.0f);
            if (purified) {
                ThirstData.addThirst(serverPlayer, thirstRestore);
                serverPlayer.removeEffect(ModEffects.dehydrationHolder());
            } else {
                ThirstData.addThirst(serverPlayer, thirstRestore);
                serverPlayer.addEffect(new MobEffectInstance(ModEffects.dehydrationHolder(), 200, 0));
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0));
            }
        }

        if (player != null) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        if (player == null || !player.getAbilities().instabuild) {
            if (stack.isEmpty()) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }
            if (player != null && !player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
                player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, user, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String key = purified ? "tooltip.raftcraft.fresh_water" : "tooltip.raftcraft.sea_water";
        tooltip.accept(Component.translatable(key).withStyle(purified ? ChatFormatting.AQUA : ChatFormatting.RED));
    }
}
