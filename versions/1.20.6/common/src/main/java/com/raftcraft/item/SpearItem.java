package com.raftcraft.item;

import com.raftcraft.Constants;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * Extended-reach Spear weapon for defending the raft against sharks.
 */
public class SpearItem extends Item {
    private static final java.util.UUID SPEAR_REACH_UUID = java.util.UUID.fromString("9b2f5a12-4c3e-4d8a-9f11-7a3e6b21c401");
    private final float bonusSharkDamage;

    public SpearItem(float attackDamage, float attackSpeed, double extraReach, float bonusSharkDamage, Properties properties) {
        super(properties.attributes(createAttributes(attackDamage, attackSpeed, extraReach)));
        this.bonusSharkDamage = bonusSharkDamage;
    }

    private static ItemAttributeModifiers createAttributes(float attackDamage, float attackSpeed, double extraReach) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", attackDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", attackSpeed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE,
                        new AttributeModifier(SPEAR_REACH_UUID, "Spear reach", extraReach, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        if (target instanceof SharkEntity && !attacker.level().isClientSide) {
            target.hurt(attacker.level().damageSources().mobAttack(attacker), bonusSharkDamage);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.raftcraft.spear").withStyle(ChatFormatting.AQUA));
    }
}
