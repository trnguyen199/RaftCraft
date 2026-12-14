package com.raftcraft.block;

import com.raftcraft.network.RaftPayloads;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import javax.annotation.Nullable;

/**
 * Ship Anchor block. When lowered (ANCHORED = true), locks sleep-based sea shift
 * so players can keep exploring the current island across multiple days.
 */
public class AnchorBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ANCHORED = BooleanProperty.create("anchored");
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 15.0, 14.0);

    public AnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ANCHORED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANCHORED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(ANCHORED, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(World level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerWorld) {
            RaftWorldState.get((ServerWorld) level).setAnchorState(pos, state.getValue(ANCHORED));
        }
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!level.isClientSide && level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            boolean next = !state.getValue(ANCHORED);
            sw.setBlock(pos, state.setValue(ANCHORED, next), 3);
            RaftWorldState raftState = RaftWorldState.get(sw);
            raftState.setAnchorState(pos, next);

            sw.playSound(null, pos, next ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK,
                    SoundCategory.BLOCKS, 1.0f, next ? 0.8f : 1.2f);
            player.displayClientMessage(new TranslationTextComponent(next ? "message.raftcraft.anchor_dropped" : "message.raftcraft.anchor_raised"), true);

            for (ServerPlayerEntity sp : sw.players()) {
                RaftPayloads.sendIslandTarget(sp, raftState.getLastIslandCenter() != null, raftState.getLastIslandCenter(), raftState.isAnchored());
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            RaftWorldState raftState = RaftWorldState.get(sw);
            raftState.setAnchorState(pos, false);
            for (ServerPlayerEntity sp : sw.players()) {
                RaftPayloads.sendIslandTarget(sp, raftState.getLastIslandCenter() != null, raftState.getLastIslandCenter(), raftState.isAnchored());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
