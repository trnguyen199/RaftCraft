package com.raftcraft.block;

import com.raftcraft.network.RaftPayloads;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANCHORED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(ANCHORED, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sw) {
            RaftWorldState.get(sw).setAnchorState(pos, state.getValue(ANCHORED));
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level instanceof ServerLevel sw) {
            boolean next = !state.getValue(ANCHORED);
            sw.setBlock(pos, state.setValue(ANCHORED, next), Block.UPDATE_ALL);
            RaftWorldState raftState = RaftWorldState.get(sw);
            raftState.setAnchorState(pos, next);

            sw.playSound(null, pos, next ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK,
                    SoundSource.BLOCKS, 1.0f, next ? 0.8f : 1.2f);
            player.displayClientMessage(Component.translatable(next ? "message.raftcraft.anchor_dropped" : "message.raftcraft.anchor_raised"), true);

            for (ServerPlayer sp : sw.players()) {
                RaftPayloads.sendIslandTarget(sp, raftState.getLastIslandCenter() != null, raftState.getLastIslandCenter(), raftState.isAnchored());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sw) {
            RaftWorldState raftState = RaftWorldState.get(sw);
            raftState.setAnchorState(pos, false);
            for (ServerPlayer sp : sw.players()) {
                RaftPayloads.sendIslandTarget(sp, raftState.getLastIslandCenter() != null, raftState.getLastIslandCenter(), raftState.isAnchored());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
