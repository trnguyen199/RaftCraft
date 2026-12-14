package com.raftcraft.block;

import com.raftcraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tropical Palm Sapling that grows into a Palm Tree on sand or grass.
 */
public class PalmSaplingBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 12.0, 12.0);

    public PalmSaplingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Blocks.SAND) || below.is(Blocks.RED_SAND) || below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.DIRT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(7) == 0) {
            growPalmTree(level, pos, random);
        }
    }

    public static void growPalmTree(ServerLevel level, BlockPos base, RandomSource random) {
        int height = 4 + random.nextInt(2);
        int leanX = random.nextBoolean() ? 1 : -1;
        int leanZ = random.nextInt(3) - 1;

        for (int i = 0; i < height; i++) {
            int ox = (i >= height - 2) ? leanX : 0;
            int oz = (i >= height - 1) ? leanZ : 0;
            BlockPos logPos = base.offset(ox, i, oz);
            if (level.getBlockState(logPos).isAir() || i == 0) {
                level.setBlock(logPos, ModBlocks.PALM_LOG.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        BlockPos top = base.offset(leanX, height, leanZ);
        setLeaf(level, top);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 2 && !(dx == 0 && dz == 0)) {
                    setLeaf(level, top.offset(dx, 0, dz));
                }
            }
        }
        setLeaf(level, top.offset(2, -1, 0));
        setLeaf(level, top.offset(-2, -1, 0));
        setLeaf(level, top.offset(0, -1, 2));
        setLeaf(level, top.offset(0, -1, -2));
    }

    private static void setLeaf(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, ModBlocks.PALM_LEAVES.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
