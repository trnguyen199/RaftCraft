package com.raftcraft;

import com.mojang.brigadier.CommandDispatcher;
import com.raftcraft.command.RaftCraftCommand;
import com.raftcraft.platform.Services;
import com.raftcraft.thirst.ThirstData;
import com.raftcraft.world.RaftWorldHelper;
import com.raftcraft.world.SleepWorldShiftManager;
import net.minecraft.command.CommandSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Shared initialization & cross-loader gameplay event dispatch for RaftCraft.
 */
public final class RaftCraftCommon {
    private RaftCraftCommon() {}

    public static void init() {
        Constants.LOG.info("RaftCraft common initialized on {}", Services.PLATFORM.getPlatformName());
    }

    public static void registerCommands(CommandDispatcher<CommandSource> dispatcher) {
        RaftCraftCommand.register(dispatcher);
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        ThirstData.onPlayerJoin(player);
        RaftWorldHelper.onPlayerJoin(player);
    }

    public static void onPlayerDisconnect(ServerPlayerEntity player) {
        RaftWorldHelper.onPlayerDisconnect(player);
    }

    public static void onPlayerRespawn(ServerPlayerEntity newPlayer, boolean endConquered) {
        ThirstData.onPlayerRespawn(newPlayer, endConquered);
        RaftWorldHelper.onPlayerRespawn(newPlayer, endConquered);
    }

    public static void onPlayerChangedDimension(ServerPlayerEntity player) {
        RaftWorldHelper.onPlayerChangedDimension(player);
    }

    public static void onStopSleeping(ServerPlayerEntity player) {
        SleepWorldShiftManager.onStopSleeping(player);
    }

    public static ActionResult<ItemStack> onUseItem(PlayerEntity player, World level, Hand hand) {
        return ThirstData.onUseItem(player, level, hand);
    }

    public static void onServerTick(MinecraftServer server) {
        ThirstData.tickServer(server);
    }

    public static void onLevelTick(ServerWorld level) {
        RaftWorldHelper.onLevelTick(level);
    }
}
