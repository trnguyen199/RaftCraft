package com.raftcraft.item;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

import java.util.List;

/**
 * Tropical coconut: restores both hunger and thirst when eaten!
 */
public class CoconutItem extends Item {
    public CoconutItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World level, LivingEntity user) {
        ItemStack result = super.finishUsingItem(stack, level, user);
        if (user instanceof ServerPlayerEntity) {
            ServerPlayerEntity sp = (ServerPlayerEntity) user;
            ThirstData.addThirst(sp, 5);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.raftcraft.coconut").withStyle(TextFormatting.GREEN));
    }
}
