package com.raftcraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.entity.SharkEntity;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.thirst.ThirstData;
import com.raftcraft.world.RaftWorldHelper;
import com.raftcraft.world.RaftWorldState;
import com.raftcraft.world.SleepWorldShiftManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class RaftCraftCommand {
    private RaftCraftCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("raftcraft")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    RaftWorldState state = RaftWorldState.get(level);
                    boolean isRaft = RaftWorldHelper.isRaftSurvivalWorld(level);
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "RaftSurvival=" + isRaft
                                    + ", RaftBlocks=" + state.getRaftBlocks().size()
                                    + ", Anchored=" + state.isAnchored()
                                    + ", Sails=" + state.getActiveSailCount()
                                    + ", Island=" + state.getLastIslandCenter()
                    ), false);
                    return 1;
                }))
                .then(Commands.literal("shift").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    RaftWorldState state = RaftWorldState.get(level);
                    long day = level.getOverworldClockTime() / 24000L;
                    SleepWorldShiftManager.performWorldShift(level, state, day, true);
                    return 1;
                }))
                .then(Commands.literal("spawndebris").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    FloatingDebrisEntity debris = FloatingDebrisEntity.create(
                            level, player.getX(), 62.12, player.getZ() - 12.0, level.getRandom().nextInt(5));
                    level.addFreshEntity(debris);
                    return 1;
                }))
                .then(Commands.literal("spawnshark").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    SharkEntity shark = new SharkEntity(ModEntities.SHARK, level);
                    shark.setPos(16.0, 61.85, 0.0);
                    level.addFreshEntity(shark);
                    return 1;
                }))
                .then(Commands.literal("thirst").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 20))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int val = IntegerArgumentType.getInteger(ctx, "value");
                                    ThirstData.setThirst(player, val);
                                    return 1;
                                })))
        );
    }
}
