package com.raftcraft.network;

import com.raftcraft.Constants;
import com.raftcraft.platform.Services;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

public final class RaftPayloads {
    public static final ResourceLocation THIRST_CHANNEL = Constants.id("thirst_sync");
    public static final ResourceLocation ISLAND_CHANNEL = Constants.id("island_target");

    public static final class ThirstSyncPayload {
        private final int thirst;

        public ThirstSyncPayload(int thirst) {
            this.thirst = thirst;
        }

        public int thirst() {
            return thirst;
        }

        public void encode(PacketBuffer buf) {
            buf.writeVarInt(thirst);
        }

        public static ThirstSyncPayload decode(PacketBuffer buf) {
            return new ThirstSyncPayload(buf.readVarInt());
        }
    }

    public static final class IslandTargetPayload {
        private final boolean hasIsland;
        private final BlockPos center;
        private final boolean anchored;

        public IslandTargetPayload(boolean hasIsland, BlockPos center, boolean anchored) {
            this.hasIsland = hasIsland;
            this.center = center;
            this.anchored = anchored;
        }

        public boolean hasIsland() {
            return hasIsland;
        }

        public BlockPos center() {
            return center;
        }

        public boolean anchored() {
            return anchored;
        }

        public void encode(PacketBuffer buf) {
            buf.writeBoolean(hasIsland);
            buf.writeBlockPos(center == null ? BlockPos.ZERO : center);
            buf.writeBoolean(anchored);
        }

        public static IslandTargetPayload decode(PacketBuffer buf) {
            return new IslandTargetPayload(buf.readBoolean(), buf.readBlockPos(), buf.readBoolean());
        }
    }

    private RaftPayloads() {}

    public static void sendThirst(ServerPlayerEntity player, int thirst) {
        Services.PLATFORM.sendThirstSync(player, thirst);
    }

    public static void sendIslandTarget(ServerPlayerEntity player, boolean hasIsland, BlockPos center, boolean anchored) {
        Services.PLATFORM.sendIslandTarget(player, hasIsland, center == null ? BlockPos.ZERO : center, anchored);
    }
}
