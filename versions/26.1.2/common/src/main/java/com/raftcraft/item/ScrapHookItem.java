package com.raftcraft.item;

import com.raftcraft.entity.ScrapHookEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Throws a ScrapHookEntity 15-20 blocks to latch onto FloatingDebrisEntity and reel it onto the raft.
 */
public class ScrapHookItem extends Item {
    private static final Map<UUID, Integer> ACTIVE_HOOKS = new HashMap<>();

    public ScrapHookItem(Properties properties) {
        super(properties);
    }

    public static boolean hasActiveHook(Player player) {
        Integer id = ACTIVE_HOOKS.get(player.getUUID());
        if (id == null) return false;
        Entity e = player.level().getEntity(id);
        return e instanceof ScrapHookEntity hook && !hook.isRemoved();
    }

    public static void clearPlayer(UUID uuid) {
        ACTIVE_HOOKS.remove(uuid);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);

        if (!level.isClientSide() && level instanceof ServerLevel sw) {
            Integer existingId = ACTIVE_HOOKS.get(user.getUUID());
            if (existingId != null) {
                Entity existing = sw.getEntity(existingId);
                if (existing instanceof ScrapHookEntity hook && !hook.isRemoved()) {
                    hook.setReeling(true);
                    level.playSound(null, user.getX(), user.getY(), user.getZ(),
                            SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.8f, 1.0f);
                    return InteractionResult.SUCCESS_SERVER;
                }
            }

            ScrapHookEntity hook = new ScrapHookEntity(level, user);
            hook.shootFromRotation(user, user.getXRot(), user.getYRot(), 0.0f, 1.65f, 0.8f);
            level.addFreshEntity(hook);
            ACTIVE_HOOKS.put(user.getUUID(), hook.getId());

            level.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8f, 0.9f);
            stack.hurtAndBreak(1, user, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }

        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.raftcraft.scrap_hook").withStyle(ChatFormatting.GRAY));
    }
}
