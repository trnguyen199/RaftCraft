package com.raftcraft.block;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import javax.annotation.Nullable;

/**
 * Core wooden raft platform block. Can be reinforced in-place using an Iron Nail.
 */
public class RaftPlankBlock extends Block {
    public RaftPlankBlock(Properties properties) {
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

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() == ModItems.IRON_NAIL) {
            if (!level.isClientSide && level instanceof ServerWorld) {
                ServerWorld sw = (ServerWorld) level;
                sw.setBlockAndUpdate(pos, ModBlocks.REINFORCED_RAFT_PLANK.defaultBlockState());
                RaftWorldState raftState = RaftWorldState.get(sw);
                raftState.addRaftBlock(pos);
                raftState.clearRaftBite(pos);
                sw.destroyBlockProgress(pos.hashCode(), pos, -1);
                if (!player.abilities.instabuild) {
                    stack.shrink(1);
                }
                sw.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundCategory.BLOCKS, 0.55f, 1.35f);
                sw.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0.05);
            }
            return ActionResultType.sidedSuccess(level.isClientSide);
        }
        return super.use(state, level, pos, player, hand, hit);
    }
}
