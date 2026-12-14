package com.raftcraft.item;


import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

import java.util.List;

/**
 * Opens the standalone client-side Survival Guide screen without pausing multiplayer worlds.
 */
public class SurvivalGuideItem extends Item {
    public static Runnable clientOpenGuide = () -> {};

    public SurvivalGuideItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        if (level.isClientSide) {
            clientOpenGuide.run();
        }
        return ActionResult.sidedSuccess(user.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.raftcraft.survival_guide").withStyle(TextFormatting.YELLOW));
    }
}
