package com.raftcraft.network;

import com.raftcraft.Constants;
import com.raftcraft.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class RaftPayloads {

    public record ThirstSyncPayload(int thirst) implements CustomPacketPayload {
        public static final Type<ThirstSyncPayload> TYPE = new Type<>(Constants.id("thirst_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ThirstSyncPayload> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, ThirstSyncPayload::thirst, ThirstSyncPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record IslandTargetPayload(boolean hasIsland, BlockPos center, boolean anchored) implements CustomPacketPayload {
        public static final Type<IslandTargetPayload> TYPE = new Type<>(Constants.id("island_target"));
        public static final StreamCodec<RegistryFriendlyByteBuf, IslandTargetPayload> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, IslandTargetPayload::hasIsland,
                        BlockPos.STREAM_CODEC, IslandTargetPayload::center,
                        ByteBufCodecs.BOOL, IslandTargetPayload::anchored,
                        IslandTargetPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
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
