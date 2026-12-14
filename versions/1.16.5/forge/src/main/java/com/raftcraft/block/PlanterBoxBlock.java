package com.raftcraft.block;

import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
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
 * Planter box for growing Coconuts, Melons, Potatoes, and Wheat directly on the raft.
 */
public class PlanterBoxBlock extends ContainerBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0);

    public PlanterBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public @Nullable TileEntity newBlockEntity(IBlockReader level) {
        return new PlanterBoxBlockEntity();
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        TileEntity te = level.getBlockEntity(pos);
        if (te instanceof PlanterBoxBlockEntity) {
            PlanterBoxBlockEntity planter = (PlanterBoxBlockEntity) te;
            if (planter.getCropType() == PlanterBoxBlockEntity.CROP_NONE) {
                int crop = PlanterBoxBlockEntity.cropFromItem(stack.getItem());
                if (crop != PlanterBoxBlockEntity.CROP_NONE) {
                    if (!level.isClientSide) {
                        planter.plant(crop, level, pos);
                        if (!player.abilities.instabuild) {
                            stack.shrink(1);
                        }
                        level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundCategory.BLOCKS, 0.9f, 1.0f);
                    }
                    return ActionResultType.sidedSuccess(level.isClientSide);
                }
            } else if (stack.getItem() == ModItems.FRESH_WATER_BOTTLE || stack.getItem() == Items.BONE_MEAL) {
                if (planter.getGrowthStage() < 3) {
                    if (!level.isClientSide && level instanceof ServerWorld) {
                        ServerWorld sw = (ServerWorld) level;
                        planter.boostGrowth(sw, pos);
                        if (!player.abilities.instabuild) {
                            if (stack.getItem() == ModItems.FRESH_WATER_BOTTLE) {
                                stack.shrink(1);
                                ItemStack glass = new ItemStack(Items.GLASS_BOTTLE);
                                if (!player.inventory.add(glass)) {
                                    player.drop(glass, false);
                                }
                            } else {
                                stack.shrink(1);
                            }
                        }
                        sw.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.02);
                        sw.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundCategory.BLOCKS, 0.8f, 1.1f);
                    }
                    return ActionResultType.sidedSuccess(level.isClientSide);
                }
            }

            if (!level.isClientSide) {
                if (planter.getCropType() == PlanterBoxBlockEntity.CROP_NONE) {
                    player.displayClientMessage(new TranslationTextComponent("message.raftcraft.planter_empty"), true);
                } else if (planter.getGrowthStage() >= 3) {
                    planter.harvest(level, pos, player);
                } else {
                    player.displayClientMessage(new TranslationTextComponent("message.raftcraft.planter_growing", planter.getGrowthStage(), 3), true);
                }
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof PlanterBoxBlockEntity) {
                PlanterBoxBlockEntity planter = (PlanterBoxBlockEntity) te;
                if (planter.getCropType() != PlanterBoxBlockEntity.CROP_NONE) {
                    InventoryHelper.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, planter.getSeedStack());
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
