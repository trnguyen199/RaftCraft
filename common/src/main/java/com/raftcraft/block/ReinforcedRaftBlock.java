package com.raftcraft.block;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Iron-reinforced raft edge block. Completely immune to Shark bites.
 */
public class ReinforcedRaftBlock extends Block {
    public ReinforcedRaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sw) {
            RaftWorldState.get(sw).addRaftBlock(pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerLevel sw && !newState.is(ModBlocks.RAFT_PLANK) && !newState.is(ModBlocks.REINFORCED_RAFT_PLANK)) {
            RaftWorldState.get(sw).removeRaftBlock(pos);
        }
    }
}
