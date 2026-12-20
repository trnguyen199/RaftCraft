package com.raftcraft;

import com.mojang.brigadier.CommandDispatcher;
import com.raftcraft.command.RaftCraftCommand;
import com.raftcraft.config.RaftCraftConfig;
import com.raftcraft.platform.Services;
import com.raftcraft.thirst.ThirstData;
import com.raftcraft.world.RaftWorldHelper;
import com.raftcraft.world.SleepWorldShiftManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Shared initialization & cross-loader gameplay event dispatch for RaftCraft.
 */
public final class RaftCraftCommon {
    private RaftCraftCommon() {}

    public static void init() {
        RaftCraftConfig.load();
        Constants.LOG.info("RaftCraft common initialized on {}", Services.PLATFORM.getPlatformName());
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        RaftCraftCommand.register(dispatcher);
    }

    public static void onPlayerJoin(ServerPlayer player) {
        ThirstData.onPlayerJoin(player);
        RaftWorldHelper.onPlayerJoin(player);
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        RaftWorldHelper.onPlayerDisconnect(player);
    }

    public static void onPlayerRespawn(ServerPlayer newPlayer, boolean endConquered) {
        ThirstData.onPlayerRespawn(newPlayer, endConquered);
        RaftWorldHelper.onPlayerRespawn(newPlayer, endConquered);
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        RaftWorldHelper.onPlayerChangedDimension(player);
    }

    public static void onStopSleeping(ServerPlayer player) {
        SleepWorldShiftManager.onStopSleeping(player);
    }

    public static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
        return ThirstData.onUseItem(player, level, hand);
    }

    public static void onServerTick(MinecraftServer server) {
        ThirstData.tickServer(server);
    }

    public static void onLevelTick(ServerLevel level) {
        RaftWorldHelper.onLevelTick(level);
    }
}
