package com.raftcraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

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
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (level.isClientSide) {
            clientOpenGuide.run();
        }
        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.raftcraft.survival_guide").withStyle(ChatFormatting.YELLOW));
    }
}
