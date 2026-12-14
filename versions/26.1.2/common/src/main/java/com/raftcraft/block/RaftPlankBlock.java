package com.raftcraft.block;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModItems;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Core wooden raft platform block. Can be reinforced in-place using an Iron Nail.
 */
public class RaftPlankBlock extends Block {
    public RaftPlankBlock(Properties properties) {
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
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel sw, BlockPos pos, boolean movedByPiston) {
        BlockState current = sw.getBlockState(pos);
        if (!current.is(ModBlocks.RAFT_PLANK) && !current.is(ModBlocks.REINFORCED_RAFT_PLANK)) {
            RaftWorldState.get(sw).removeRaftBlock(pos);
        }
        super.affectNeighborsAfterRemoval(state, sw, pos, movedByPiston);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModItems.IRON_NAIL)) {
            if (!level.isClientSide() && level instanceof ServerLevel sw) {
                sw.setBlockAndUpdate(pos, ModBlocks.REINFORCED_RAFT_PLANK.defaultBlockState());
                RaftWorldState raftState = RaftWorldState.get(sw);
                raftState.addRaftBlock(pos);
                raftState.clearRaftBite(pos);
                sw.destroyBlockProgress(pos.hashCode(), pos, -1);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                sw.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.55f, 1.35f);
                sw.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0.05);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
