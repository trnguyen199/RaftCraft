package com.raftcraft.block;

import com.raftcraft.block.entity.CollectionNetBlockEntity;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkHooks;
import javax.annotation.Nullable;

/**
 * Passive raft-edge net that catches drifting FloatingDebrisEntity and ItemEntity into an 18-slot inventory.
 */
public class CollectionNetBlock extends ContainerBlock {
    private static final VoxelShape SHAPE = Block.box(0.0, 4.0, 0.0, 16.0, 14.0, 16.0);

    public CollectionNetBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable TileEntity newBlockEntity(IBlockReader level) {
        return new CollectionNetBlockEntity();
    }

    @Override
    public void setPlacedBy(World level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerWorld) {
            RaftWorldState.get((ServerWorld) level).addRaftBlock(pos);
        }
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayerEntity) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof CollectionNetBlockEntity) {
                NetworkHooks.openGui((ServerPlayerEntity) player, (CollectionNetBlockEntity) te);
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof CollectionNetBlockEntity) {
                InventoryHelper.dropContents(level, pos, (CollectionNetBlockEntity) te);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            if (level instanceof ServerWorld) {
                RaftWorldState.get((ServerWorld) level).removeRaftBlock(pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
