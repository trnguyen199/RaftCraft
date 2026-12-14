package com.raftcraft.block;

import com.raftcraft.block.entity.WaterPurifierBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;
import javax.annotation.Nullable;

import java.util.Random;

/**
 * Distills Sea Water Bottles into Fresh Water Bottles using wooden fuel.
 */
public class WaterPurifierBlock extends ContainerBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public WaterPurifierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockItemUseContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public @Nullable TileEntity newBlockEntity(IBlockReader level) {
        return new WaterPurifierBlockEntity();
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayerEntity) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof WaterPurifierBlockEntity) {
                NetworkHooks.openGui((ServerPlayerEntity) player, (WaterPurifierBlockEntity) te);
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof WaterPurifierBlockEntity) {
                InventoryHelper.dropContents(level, pos, (WaterPurifierBlockEntity) te);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, World level, BlockPos pos, Random random) {
        if (state.getValue(LIT)) {
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.95;
            double z = pos.getZ() + 0.5;
            level.addParticle(ParticleTypes.CLOUD, x, y, z, 0.0, 0.03, 0.0);
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.FLAME,
                        x + (random.nextDouble() - 0.5) * 0.3,
                        pos.getY() + 0.25,
                        z + (random.nextDouble() - 0.5) * 0.3,
                        0.0, 0.01, 0.0);
            }
        }
    }
}
