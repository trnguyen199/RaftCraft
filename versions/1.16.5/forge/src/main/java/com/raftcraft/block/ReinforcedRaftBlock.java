package com.raftcraft.block;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import javax.annotation.Nullable;

/**
 * Iron-reinforced raft edge block. Completely immune to Shark bites.
 */
public class ReinforcedRaftBlock extends Block {
    public ReinforcedRaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(World level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            RaftWorldState.get(sw).addRaftBlock(pos);
        }
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerWorld && !newState.is(ModBlocks.RAFT_PLANK) && !newState.is(ModBlocks.REINFORCED_RAFT_PLANK)) {
            RaftWorldState.get((ServerWorld) level).removeRaftBlock(pos);
        }
    }
}
