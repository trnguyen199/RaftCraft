package com.raftcraft.thirst;

import com.raftcraft.config.RaftCraftConfig;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModEffects;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ThirstData {
    public static final int MAX_THIRST = 20;

    private static final Map<UUID, Float> EXHAUSTION = new HashMap<>();
    private static final Map<UUID, Integer> DEHYDRATION_TICKS = new HashMap<>();

    private ThirstData() {}

    public static int getThirst(ServerPlayer player) {
        ThirstSavedData data = ThirstSavedData.get(player.server);
        return Math.max(0, Math.min(MAX_THIRST, data.getThirst(player.getUUID())));
    }

    public static void setThirst(ServerPlayer player, int value) {
        int clamped = Math.max(0, Math.min(MAX_THIRST, value));
        ThirstSavedData data = ThirstSavedData.get(player.server);
        int prev = data.getThirst(player.getUUID());
        data.setThirst(player.getUUID(), clamped);
        if (clamped != prev) {
            RaftPayloads.sendThirst(player, clamped);
        }
    }

    public static void addThirst(ServerPlayer player, int delta) {
        setThirst(player, getThirst(player) + delta);
    }

    public static void clearPlayer(UUID uuid) {
        EXHAUSTION.remove(uuid);
        DEHYDRATION_TICKS.remove(uuid);
    }

    public static void onPlayerJoin(ServerPlayer player) {
        RaftPayloads.sendThirst(player, getThirst(player));
    }

    public static void onPlayerRespawn(ServerPlayer player, boolean endConquered) {
        if (!endConquered) {
            ThirstSavedData.get(player.server).setThirst(player.getUUID(), MAX_THIRST);
            EXHAUSTION.remove(player.getUUID());
            DEHYDRATION_TICKS.remove(player.getUUID());
        }
        RaftPayloads.sendThirst(player, getThirst(player));
    }

    public static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE)) {
            return InteractionResultHolder.pass(stack);
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(5.0));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.SOURCE_ONLY,
                player
        ));
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                boolean isSeaWater = false;
                if (level instanceof ServerLevel sw && RaftWorldHelper.isRaftSurvivalWorld(sw)) {
                    isSeaWater = true;
                } else {
                    Holder<Biome> biome = level.getBiome(pos);
                    if (biome.is(Biomes.OCEAN)
                            || biome.is(Biomes.DEEP_OCEAN)
                            || biome.is(Biomes.WARM_OCEAN)
                            || biome.is(Biomes.LUKEWARM_OCEAN)
                            || biome.is(Biomes.COLD_OCEAN)
                            || biome.is(Biomes.DEEP_LUKEWARM_OCEAN)
                            || biome.is(Biomes.DEEP_COLD_OCEAN)) {
                        isSeaWater = true;
                    }
                }
                if (isSeaWater) {
                    level.playSound(player, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0f, 1.0f);
                    if (!level.isClientSide) {
                        ItemStack seaBottle = new ItemStack(ModItems.SEA_WATER_BOTTLE);
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                            if (stack.isEmpty()) {
                                player.setItemInHand(hand, seaBottle);
                            } else if (!player.getInventory().add(seaBottle)) {
                                player.drop(seaBottle, false);
                            }
                        } else {
                            player.getInventory().add(seaBottle);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
                }
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
                continue;
            }
            ServerLevel level = player.serverLevel();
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
            drain *= Math.max(0.1f, RaftCraftConfig.get().thirstDrainMultiplier);

            UUID uuid = player.getUUID();
            float ex = EXHAUSTION.getOrDefault(uuid, 0f) + drain;
            if (ex >= 4.0f) {
                ex -= 4.0f;
                int current = getThirst(player);
                if (current > 0) {
                    setThirst(player, current - 1);
                    if (current - 1 == 4) {
                        player.displayClientMessage(Component.translatable("message.raftcraft.thirst_low"), true);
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
                        DamageSource src = level.damageSources().starve();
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
