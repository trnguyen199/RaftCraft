package com.raftcraft.item;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.registry.ModEffects;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DrinkHelper;
import net.minecraft.item.Items;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.UseAction;
import net.minecraft.world.World;

import java.util.List;

public class DrinkableBottleItem extends Item {
    private final boolean purified;
    private final int thirstRestore;

    public DrinkableBottleItem(boolean purified, int thirstRestore, Properties properties) {
        super(properties);
        this.purified = purified;
        this.thirstRestore = thirstRestore;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World level, LivingEntity user) {
        PlayerEntity player = user instanceof PlayerEntity ? (PlayerEntity) user : null;
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
            if (purified) {
                ThirstData.addThirst(serverPlayer, thirstRestore);
                serverPlayer.removeEffect(ModEffects.DEHYDRATION_EFFECT);
            } else {
                ThirstData.addThirst(serverPlayer, thirstRestore);
                serverPlayer.addEffect(new EffectInstance(ModEffects.DEHYDRATION_EFFECT, 200, 0));
                serverPlayer.addEffect(new EffectInstance(Effects.CONFUSION, 120, 0));
            }
        }

        if (player != null) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.abilities.instabuild) {
                stack.shrink(1);
            }
        }

        if (player == null || !player.abilities.instabuild) {
            if (stack.isEmpty()) {
                return new ItemStack(Items.GLASS_BOTTLE);
            }
            if (player != null && !player.inventory.add(new ItemStack(Items.GLASS_BOTTLE))) {
                player.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAction getUseAnimation(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        return DrinkHelper.useDrink(level, user, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        String key = purified ? "tooltip.raftcraft.fresh_water" : "tooltip.raftcraft.sea_water";
        tooltip.add(new TranslationTextComponent(key).withStyle(purified ? TextFormatting.AQUA : TextFormatting.RED));
    }
}
