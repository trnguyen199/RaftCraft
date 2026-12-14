package com.raftcraft.client;

import net.minecraft.util.math.BlockPos;

/**
 * Holds client-side synced RaftCraft state (thirst & active island target).
 */
public final class ClientWorldState {
    private static int thirst = 20;
    private static boolean hasIsland = false;
    private static BlockPos islandCenter = BlockPos.ZERO;
    private static boolean anchored = false;

    private ClientWorldState() {}

    public static int getThirst() {
        return thirst;
    }

    public static void setThirst(int value) {
        thirst = Math.max(0, Math.min(20, value));
    }

    public static boolean hasIsland() {
        return hasIsland;
    }

    public static BlockPos getIslandCenter() {
        return islandCenter;
    }

    public static boolean isAnchored() {
        return anchored;
    }

    public static void setIslandTarget(boolean has, BlockPos center, boolean isAnchored) {
        hasIsland = has;
        islandCenter = center == null ? BlockPos.ZERO : center;
        anchored = isAnchored;
    }

    public static void reset() {
        thirst = 20;
        hasIsland = false;
        islandCenter = BlockPos.ZERO;
        anchored = false;
    }
}
