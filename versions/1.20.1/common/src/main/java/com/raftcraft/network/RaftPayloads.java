package com.raftcraft.network;

import com.raftcraft.Constants;
import com.raftcraft.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class RaftPayloads {
    public static final ResourceLocation THIRST_CHANNEL = Constants.id("thirst_sync");
    public static final ResourceLocation ISLAND_CHANNEL = Constants.id("island_target");

    public record ThirstSyncPayload(int thirst) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(thirst);
        }

        public static ThirstSyncPayload decode(FriendlyByteBuf buf) {
            return new ThirstSyncPayload(buf.readVarInt());
        }
    }

    public record IslandTargetPayload(boolean hasIsland, BlockPos center, boolean anchored) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(hasIsland);
            buf.writeBlockPos(center == null ? BlockPos.ZERO : center);
            buf.writeBoolean(anchored);
        }

        public static IslandTargetPayload decode(FriendlyByteBuf buf) {
            return new IslandTargetPayload(buf.readBoolean(), buf.readBlockPos(), buf.readBoolean());
        }
    }

    private RaftPayloads() {}

    public static void sendThirst(ServerPlayer player, int thirst) {
        Services.PLATFORM.sendThirstSync(player, thirst);
    }

    public static void sendIslandTarget(ServerPlayer player, boolean hasIsland, BlockPos center, boolean anchored) {
        Services.PLATFORM.sendIslandTarget(player, hasIsland, center == null ? BlockPos.ZERO : center, anchored);
    }
}
