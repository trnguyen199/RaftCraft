package com.raftcraft.block;

import com.mojang.serialization.MapCodec;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Planter box for growing Coconuts, Melons, Potatoes, and Wheat directly on the raft.
 */
public class PlanterBoxBlock extends BaseEntityBlock {
    public static final MapCodec<PlanterBoxBlock> CODEC = simpleCodec(PlanterBoxBlock::new);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0);

    public PlanterBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlanterBoxBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.PLANTER_BOX, PlanterBoxBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlanterBoxBlockEntity planter)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        if (planter.getCropType() == PlanterBoxBlockEntity.CROP_NONE) {
            int crop = PlanterBoxBlockEntity.cropFromItem(stack.getItem());
            if (crop != PlanterBoxBlockEntity.CROP_NONE) {
                if (!level.isClientSide) {
                    planter.plant(crop, level, pos);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.9f, 1.0f);
                }
                return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
            }
        } else if (stack.is(ModItems.FRESH_WATER_BOTTLE) || stack.is(Items.BONE_MEAL)) {
            if (planter.getGrowthStage() < 3) {
                if (!level.isClientSide && level instanceof ServerLevel sw) {
                    planter.boostGrowth(sw, pos);
                    if (!player.getAbilities().instabuild) {
                        if (stack.is(ModItems.FRESH_WATER_BOTTLE)) {
                            stack.shrink(1);
                            ItemStack glass = new ItemStack(Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(glass)) {
                                player.drop(glass, false);
                            }
                        } else {
                            stack.shrink(1);
                        }
                    }
                    sw.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.02);
                    sw.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.8f, 1.1f);
                }
                return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PlanterBoxBlockEntity planter) {
            if (planter.getCropType() == PlanterBoxBlockEntity.CROP_NONE) {
                player.displayClientMessage(Component.translatable("message.raftcraft.planter_empty"), true);
            } else if (planter.getGrowthStage() >= 3) {
                planter.harvest(level, pos, player);
            } else {
                player.displayClientMessage(Component.translatable("message.raftcraft.planter_growing", planter.getGrowthStage(), 3), true);
            }
        }
        return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof PlanterBoxBlockEntity planter && planter.getCropType() != PlanterBoxBlockEntity.CROP_NONE) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, planter.getSeedStack());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
