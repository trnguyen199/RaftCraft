package com.raftcraft.item;

import com.raftcraft.Constants;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Extended-reach Spear weapon for defending the raft against sharks.
 */
public class SpearItem extends Item {
    private final float bonusSharkDamage;

    public SpearItem(float attackDamage, float attackSpeed, double extraReach, float bonusSharkDamage, Properties properties) {
        super(properties.attributes(createAttributes(attackDamage, attackSpeed, extraReach)));
        this.bonusSharkDamage = bonusSharkDamage;
    }

    private static ItemAttributeModifiers createAttributes(float attackDamage, float attackSpeed, double extraReach) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, attackDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE,
                        new AttributeModifier(Constants.id("spear_reach"), extraReach, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        if (target instanceof SharkEntity && attacker.level() instanceof ServerLevel sw) {
            target.hurtServer(sw, sw.damageSources().mobAttack(attacker), bonusSharkDamage);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.raftcraft.spear").withStyle(ChatFormatting.AQUA));
    }
}
