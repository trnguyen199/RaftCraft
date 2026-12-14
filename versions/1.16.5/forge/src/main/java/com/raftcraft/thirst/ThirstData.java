package com.raftcraft.thirst;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModEffects;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ThirstData {
    public static final int MAX_THIRST = 20;

    private static final Map<UUID, Float> EXHAUSTION = new HashMap<>();
    private static final Map<UUID, Integer> DEHYDRATION_TICKS = new HashMap<>();

    private ThirstData() {}

    public static int getThirst(ServerPlayerEntity player) {
        ThirstSavedData data = ThirstSavedData.get(player.server);
        return Math.max(0, Math.min(MAX_THIRST, data.getThirst(player.getUUID())));
    }

    public static void setThirst(ServerPlayerEntity player, int value) {
        int clamped = Math.max(0, Math.min(MAX_THIRST, value));
        ThirstSavedData data = ThirstSavedData.get(player.server);
        int prev = data.getThirst(player.getUUID());
        data.setThirst(player.getUUID(), clamped);
        if (clamped != prev) {
            RaftPayloads.sendThirst(player, clamped);
        }
    }

    public static void addThirst(ServerPlayerEntity player, int delta) {
        setThirst(player, getThirst(player) + delta);
    }

    public static void clearPlayer(UUID uuid) {
        EXHAUSTION.remove(uuid);
        DEHYDRATION_TICKS.remove(uuid);
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        RaftPayloads.sendThirst(player, getThirst(player));
    }

    public static void onPlayerRespawn(ServerPlayerEntity player, boolean endConquered) {
        if (!endConquered) {
            ThirstSavedData.get(player.server).setThirst(player.getUUID(), MAX_THIRST);
            EXHAUSTION.remove(player.getUUID());
            DEHYDRATION_TICKS.remove(player.getUUID());
        }
        RaftPayloads.sendThirst(player, getThirst(player));
    }

    public static ActionResult<ItemStack> onUseItem(PlayerEntity player, World level, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() != Items.GLASS_BOTTLE) {
            return ActionResult.pass(stack);
        }

        Vector3d eye = player.getEyePosition(1.0f);
        Vector3d look = player.getViewVector(1.0f);
        Vector3d end = eye.add(look.scale(5.0));
        BlockRayTraceResult hit = level.clip(new RayTraceContext(
                eye, end,
                RayTraceContext.BlockMode.OUTLINE,
                RayTraceContext.FluidMode.SOURCE_ONLY,
                player
        ));
        if (hit.getType() == RayTraceResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                boolean isSeaWater = false;
                if (level instanceof ServerWorld && RaftWorldHelper.isRaftSurvivalWorld((ServerWorld) level)) {
                    isSeaWater = true;
                } else {
                    if (level.getBiome(pos).getBiomeCategory() == Biome.Category.OCEAN) {
                        isSeaWater = true;
                    }
                }
                if (isSeaWater) {
                    level.playSound(player, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BOTTLE_FILL, SoundCategory.NEUTRAL, 1.0f, 1.0f);
                    if (!level.isClientSide) {
                        ItemStack seaBottle = new ItemStack(ModItems.SEA_WATER_BOTTLE);
                        if (!player.abilities.instabuild) {
                            stack.shrink(1);
                            if (stack.isEmpty()) {
                                player.setItemInHand(hand, seaBottle);
                            } else if (!player.inventory.add(seaBottle)) {
                                player.drop(seaBottle, false);
                            }
                        } else {
                            player.inventory.add(seaBottle);
                        }
                    }
                    return ActionResult.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
                }
            }
        }
        return ActionResult.pass(stack);
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerList().getPlayers()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
                continue;
            }
            ServerWorld level = player.getLevel();
            boolean activeSurvival = RaftWorldHelper.isRaftSurvivalWorld(level)
                    || player.hasEffect(ModEffects.dehydrationHolder());
            if (!activeSurvival) {
                continue;
            }

            float drain = 0.0045f; // Base idle thirst drain (~44s per 1 droplet at idle)
            if (player.isSprinting()) {
                drain += 0.015f;
            } else if (player.isSwimming()) {
                drain += 0.010f;
            }
            if (level.isDay() && !level.isRaining() && level.canSeeSky(player.blockPosition())) {
                drain += 0.0025f;
            }

            UUID uuid = player.getUUID();
            float ex = EXHAUSTION.getOrDefault(uuid, 0f) + drain;
            if (ex >= 4.0f) {
                ex -= 4.0f;
                int current = getThirst(player);
                if (current > 0) {
                    setThirst(player, current - 1);
                    if (current - 1 == 4) {
                        player.displayClientMessage(new TranslationTextComponent("message.raftcraft.thirst_low"), true);
                    }
                }
            }
            EXHAUSTION.put(uuid, ex);

            int thirst = getThirst(player);
            if (thirst <= 0) {
                int ticks = DEHYDRATION_TICKS.getOrDefault(uuid, 0) + 1;
                if (ticks >= 80) {
                    ticks = 0;
                    Difficulty diff = level.getDifficulty();
                    float minHealth = (diff == Difficulty.HARD) ? 0.0f : (diff == Difficulty.NORMAL ? 1.0f : 10.0f);
                    if (player.getHealth() > minHealth) {
                        DamageSource src = DamageSource.STARVE;
                        player.hurt(src, 1.0f);
                    }
                }
                DEHYDRATION_TICKS.put(uuid, ticks);
            } else {
                DEHYDRATION_TICKS.remove(uuid);
            }
        }
    }
}
