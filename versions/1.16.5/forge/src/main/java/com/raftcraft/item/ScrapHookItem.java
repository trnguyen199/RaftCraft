package com.raftcraft.item;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.entity.ScrapHookEntity;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Throws a ScrapHookEntity 15-20 blocks to latch onto FloatingDebrisEntity and reel it onto the raft.
 */
public class ScrapHookItem extends Item {
    private static final Map<UUID, Integer> ACTIVE_HOOKS = new HashMap<>();

    public ScrapHookItem(Properties properties) {
        super(properties);
    }

    public static boolean hasActiveHook(PlayerEntity player) {
        Integer id = ACTIVE_HOOKS.get(player.getUUID());
        if (id == null) return false;
        Entity e = player.level.getEntity(id);
        return e instanceof ScrapHookEntity && !e.removed;
    }

    public static void clearPlayer(UUID uuid) {
        ACTIVE_HOOKS.remove(uuid);
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            Integer existingId = ACTIVE_HOOKS.get(user.getUUID());
            if (existingId != null) {
                Entity existing = sw.getEntity(existingId);
                if (existing instanceof ScrapHookEntity && !existing.removed) {
                    ScrapHookEntity hook = (ScrapHookEntity) existing;
                    hook.setReeling(true);
                    level.playSound(null, user.getX(), user.getY(), user.getZ(),
                            SoundEvents.FISHING_BOBBER_RETRIEVE, SoundCategory.PLAYERS, 0.8f, 1.0f);
                    return ActionResult.success(stack);
                }
            }

            ScrapHookEntity hook = new ScrapHookEntity(level, user);
            hook.shootFromRotation(user, user.xRot, user.yRot, 0.0f, 1.65f, 0.8f);
            level.addFreshEntity(hook);
            ACTIVE_HOOKS.put(user.getUUID(), hook.getId());

            level.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.FISHING_BOBBER_THROW, SoundCategory.PLAYERS, 0.8f, 0.9f);
            stack.hurtAndBreak(1, user, p -> p.broadcastBreakEvent(hand));
        }

        return ActionResult.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.raftcraft.scrap_hook").withStyle(TextFormatting.GRAY));
    }
}
