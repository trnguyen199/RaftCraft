package com.raftcraft.world;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.network.RaftPayloads;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Util;
import java.util.Random;

/**
 * Handles the Sleep World Shift cycle:
 * When players sleep through the night into morning, clears the old island's MutableBoundingBox
 * (preserving the raft Safe Zone) and spawns a new tiered island 65-100 blocks away.
 */
public final class SleepWorldShiftManager {
    private SleepWorldShiftManager() {}

    public static void onStopSleeping(ServerPlayerEntity player) {
        ServerWorld level = player.getLevel();
        if (!RaftWorldHelper.isRaftSurvivalWorld(level)) return;

        long timeOfDay = level.getDayTime();
        long timeInDay = timeOfDay % 24000L;
        long currentDay = timeOfDay / 24000L;

        // Only trigger when night has actually been skipped to morning
        if (timeInDay > 1500L) return;

        RaftWorldState state = RaftWorldState.get(level);
        if (state.getLastResetDay() >= currentDay) return;

        // Multiplayer safety: ensure no survival player is currently submerged underwater when shifting
        for (ServerPlayerEntity other : level.players()) {
            if (!other.isSpectator() && !other.isCreative() && other.isUnderWater()) {
                return;
            }
        }

        performWorldShift(level, state, currentDay, false);
    }

    public static void performWorldShift(ServerWorld level, RaftWorldState state, long currentDay, boolean force) {
        state.setLastResetDay(currentDay);

        if (!force && state.isAnchored()) {
            for (ServerPlayerEntity sp : level.players()) {
                sp.sendMessage(new TranslationTextComponent("message.raftcraft.sleep_anchored"), Util.NIL_UUID);
                RaftPayloads.sendIslandTarget(sp, state.getLastIslandCenter() != null, state.getLastIslandCenter(), true);
            }
            return;
        }

        // Clear previous island safely
        BlockPos prevCenter = state.getLastIslandCenter();
        StructureBuilder.clearBoxToOcean(level, state.getLastIslandBox(), state);
        state.clearLastIsland();

        Random random = level.random;
        double angle = random.nextDouble() * Math.PI * 2.0;
        double dist = 65.0 + random.nextDouble() * 35.0;
        if (prevCenter != null) {
            double prevAngle = Math.atan2(prevCenter.getZ(), prevCenter.getX());
            double offset = Math.PI * (0.55 + random.nextDouble() * 0.90);
            angle = prevAngle + (random.nextBoolean() ? offset : -offset);
        }
        int cx = (int) Math.round(Math.cos(angle) * dist);
        int cz = (int) Math.round(Math.sin(angle) * dist);
        BlockPos center = new BlockPos(cx, RaftWorldState.RAFT_WATER_Y, cz);

        int tier;
        if (currentDay <= 5) {
            tier = (currentDay >= 4 && state.hasActiveSail() && random.nextFloat() < 0.25f) ? 2 : 1;
        } else if (currentDay <= 14) {
            tier = (currentDay >= 12 && state.hasActiveSail() && random.nextFloat() < 0.25f) ? 3 : 2;
        } else {
            tier = 3;
        }

        String spawnedName = StructureBuilder.spawnTieredIsland(level, state, center, tier);

        for (ServerPlayerEntity sp : level.players()) {
            RaftPayloads.sendIslandTarget(sp, true, center, state.isAnchored());
            sp.sendMessage(new TranslationTextComponent("message.raftcraft.new_island_discovered",
                    new TranslationTextComponent("structure.raftcraft." + spawnedName),
                    (int) Math.round(dist)), Util.NIL_UUID);
        }
    }
}
