package com.raftcraft.world;

import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModItems;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.RotatedPillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapDoorBlock;
import net.minecraft.tileentity.BarrelTileEntity;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.Half;
import net.minecraft.state.properties.SlabType;

/**
 * Shared architectural & terrain primitives for RaftCraft's large procedural islands, ships, and rigs.
 */
public final class StructureHelper {
    private StructureHelper() {}

    public static void set(ServerWorld level, RaftWorldState state, BlockPos pos, BlockState block) {
        if (state.isProtectedSafeZone(pos)) return;
        level.setBlock(pos, block, 2);
    }

    public static void set(ServerWorld level, RaftWorldState state, int x, int y, int z, BlockState block) {
        set(level, state, new BlockPos(x, y, z), block);
    }

    public static void setIfAir(ServerWorld level, RaftWorldState state, BlockPos pos, BlockState block) {
        if (state.isProtectedSafeZone(pos)) return;
        if (level.isEmptyBlock(pos)) {
            level.setBlock(pos, block, 2);
        }
    }

    public static void fill(ServerWorld level, RaftWorldState state,
                            int x1, int y1, int z1, int x2, int y2, int z2, BlockState block) {
        int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    m.set(x, y, z);
                    if (!state.isProtectedSafeZone(m)) {
                        level.setBlock(m, block, 2);
                    }
                }
            }
        }
    }

    public static BlockState stairs(Block stairBlock, Direction facing, boolean top) {
        return stairBlock.defaultBlockState()
                .setValue(StairsBlock.FACING, facing)
                .setValue(StairsBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block slabBlock, boolean top) {
        return slabBlock.defaultBlockState()
                .setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState pillar(Block logBlock, Direction.Axis axis) {
        return logBlock.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    public static BlockState trapdoor(Block block, Direction facing, boolean top, boolean open) {
        return block.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, facing)
                .setValue(TrapDoorBlock.HALF, top ? Half.TOP : Half.BOTTOM)
                .setValue(TrapDoorBlock.OPEN, open);
    }

    public static void lantern(ServerWorld level, RaftWorldState state, int x, int y, int z, boolean hanging) {
        set(level, state, x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
    }

    public static void ladder(ServerWorld level, RaftWorldState state, int x, int y1, int y2, int z, Direction facing) {
        BlockState st = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
        for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
            set(level, state, x, y, z, st);
        }
    }

    public static void placeChest(ServerWorld level, RaftWorldState state, int x, int y, int z,
                                  Direction facing, int tier, boolean bonusLoot, Random random) {
        BlockPos pos = new BlockPos(x, y, z);
        if (state.isProtectedSafeZone(pos)) return;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 3);
        if (level.getBlockEntity(pos) instanceof ChestTileEntity) {
            ChestTileEntity chest = (ChestTileEntity) level.getBlockEntity(pos);
            StructureBuilder.fillTierChest(chest, tier, random);
            if (bonusLoot) {
                chest.setItem(8, new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1 + random.nextInt(2)));
                chest.setItem(9, new ItemStack(tier >= 2 ? Items.GOLDEN_APPLE : Items.COMPASS, 1));
                chest.setItem(10, new ItemStack(Items.GOLD_INGOT, 2 + random.nextInt(5)));
                chest.setChanged();
            }
        }
    }

    public static void placeBarrel(ServerWorld level, RaftWorldState state, int x, int y, int z,
                                   Direction facing, int tier, Random random) {
        BlockPos pos = new BlockPos(x, y, z);
        if (state.isProtectedSafeZone(pos)) return;
        level.setBlock(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing), 3);
        if (level.getBlockEntity(pos) instanceof BarrelTileEntity) {
            BarrelTileEntity barrel = (BarrelTileEntity) level.getBlockEntity(pos);
            barrel.setItem(0, new ItemStack(ModItems.RAFT_PLANK, 2 + random.nextInt(4)));
            barrel.setItem(1, new ItemStack(ModItems.VINE_ROPE, 1 + random.nextInt(3)));
            barrel.setItem(2, new ItemStack(tier >= 2 ? ModItems.FRESH_WATER_BOTTLE : ModItems.SEA_WATER_BOTTLE, 1 + random.nextInt(2)));
            if (random.nextFloat() < 0.55f) {
                barrel.setItem(3, new ItemStack(tier >= 2 ? Items.IRON_NUGGET : ModItems.PLASTIC_SCRAP, 3 + random.nextInt(5)));
            }
            barrel.setChanged();
        }
    }

    public static double fbmNoise(double x, double z, long seed) {
        double n1 = valueNoise(x * 0.08, z * 0.08, seed);
        double n2 = valueNoise(x * 0.17, z * 0.17, seed + 1013L) * 0.5;
        double n3 = valueNoise(x * 0.35, z * 0.35, seed + 2027L) * 0.25;
        return (n1 + n2 + n3) / 1.75;
    }

    private static double valueNoise(double x, double z, long seed) {
        int xi = (int) Math.floor(x);
        int zi = (int) Math.floor(z);
        double xf = x - xi;
        double zf = z - zi;
        double u = xf * xf * (3.0 - 2.0 * xf);
        double v = zf * zf * (3.0 - 2.0 * zf);

        double a = hash2D(xi, zi, seed);
        double b = hash2D(xi + 1, zi, seed);
        double c = hash2D(xi, zi + 1, seed);
        double d = hash2D(xi + 1, zi + 1, seed);

        double x1 = a + u * (b - a);
        double x2 = c + u * (d - c);
        return x1 + v * (x2 - x1);
    }

    private static double hash2D(int x, int z, long seed) {
        long h = seed ^ (x * 341873128712L) ^ (z * 132897987541L);
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        h = h ^ (h >>> 31);
        return ((h & 0xFFFFL) / 32767.5) - 1.0;
    }

    public static int findTopGroundY(ServerWorld level, int x, int z) {
        for (int y = 85; y >= 62; y--) {
            BlockPos check = new BlockPos(x, y, z);
            BlockState bs = level.getBlockState(check);
            if (!level.isEmptyBlock(check) && !bs.is(Blocks.WATER)) {
                return y;
            }
        }
        return -1;
    }

    public static void placeTallPalmTree(ServerWorld level, RaftWorldState state, BlockPos base,
                                         Random random, int height, boolean withLantern) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double dirX = Math.cos(angle);
        double dirZ = Math.sin(angle);
        double curve = 2.0 + random.nextDouble() * 1.8;

        BlockPos crown = base;
        for (int i = 0; i < height; i++) {
            double t = (double) i / Math.max(1, height - 1);
            int ox = (int) Math.round(dirX * curve * t * t);
            int oz = (int) Math.round(dirZ * curve * t * t);
            BlockPos logPos = base.offset(ox, i, oz);
            set(level, state, logPos, ModBlocks.PALM_LOG.defaultBlockState());
            if (i == 0) {
                set(level, state, logPos.north(), ModBlocks.PALM_LOG.defaultBlockState());
            }
            crown = logPos;
        }

        BlockPos top = crown.above();
        BlockState leaf = ModBlocks.PALM_LEAVES.defaultBlockState();
        set(level, state, top, leaf);
        set(level, state, top.above(), leaf);

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int idx = 0; idx < dirs.length; idx++) {
            int dx = dirs[idx][0];
            int dz = dirs[idx][1];
            boolean cardinal = idx < 4;
            int len = cardinal ? 4 : 3;
            for (int r = 1; r <= len; r++) {
                int yOff = (r <= 1) ? 1 : (r == 2 ? 0 : (r == 3 ? -1 : -2));
                BlockPos lp = top.offset(dx * r, yOff, dz * r);
                setIfAir(level, state, lp, leaf);
                if (cardinal && r == 2) {
                    setIfAir(level, state, lp.offset(dz, 0, dx), leaf);
                    setIfAir(level, state, lp.offset(-dz, 0, -dx), leaf);
                }
            }
        }

        setIfAir(level, state, crown.offset(1, -1, 0), Blocks.MELON.defaultBlockState());
        if (withLantern) {
            lantern(level, state, crown.getX() - 1, crown.getY() - 1, crown.getZ(), true);
        } else {
            setIfAir(level, state, crown.offset(0, -1, 1), ModBlocks.PALM_LEAVES.defaultBlockState());
        }
    }

    public static void placeMooredBoat(ServerWorld level, RaftWorldState state, int cx, int cz, boolean alongX,
                                       int tier, Random random) {
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState trim = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState log = pillar(Blocks.SPRUCE_LOG, alongX ? Direction.Axis.X : Direction.Axis.Z);
        for (int a = -4; a <= 4; a++) {
            int halfW = Math.abs(a) <= 2 ? 2 : (Math.abs(a) == 3 ? 1 : 0);
            for (int b = -halfW; b <= halfW; b++) {
                int x = alongX ? cx + a : cx + b;
                int z = alongX ? cz + b : cz + a;
                boolean edge = Math.abs(b) == halfW || Math.abs(a) == 4;
                set(level, state, x, 62, z, edge ? trim : plank);
                if (edge && Math.abs(a) <= 3) {
                    set(level, state, x, 63, z, slab(Blocks.DARK_OAK_SLAB, false));
                } else if (!edge) {
                    set(level, state, x, 63, z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        int bowX = alongX ? cx + 4 : cx;
        int bowZ = alongX ? cz : cz + 4;
        set(level, state, bowX, 63, bowZ, trim);
        set(level, state, bowX, 64, bowZ, Blocks.OAK_FENCE.defaultBlockState());
        lantern(level, state, bowX, 65, bowZ, false);

        set(level, state, cx, 63, cz, log);
        if (alongX) {
            placeBarrel(level, state, cx - 2, 63, cz, Direction.UP, tier, random);
            placeChest(level, state, cx + 2, 63, cz, Direction.WEST, tier, false, random);
        } else {
            placeBarrel(level, state, cx, 63, cz - 2, Direction.UP, tier, random);
            placeChest(level, state, cx, 63, cz + 2, Direction.NORTH, tier, false, random);
        }
    }
}
