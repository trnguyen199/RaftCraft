package com.raftcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import static com.raftcraft.world.StructureHelper.*;

/**
 * Rich, large-scale procedural builders for Tier 1 Islands and Tier 2 Coastal Lighthouse Harbor.
 */
public final class IslandStructureBuilders {
    private static final Block[] CORALS = {
            Blocks.TUBE_CORAL_BLOCK,
            Blocks.BRAIN_CORAL_BLOCK,
            Blocks.BUBBLE_CORAL_BLOCK,
            Blocks.FIRE_CORAL_BLOCK,
            Blocks.HORN_CORAL_BLOCK
    };

    private IslandStructureBuilders() {}

    public static BoundingBox buildSandIsland(ServerLevel level, RaftWorldState state, BlockPos center, RandomSource random) {
        int radius = 31;
        long seed = random.nextLong();
        int cx = center.getX();
        int cz = center.getZ();

        int[][] topGrid = new int[radius * 2 + 1][radius * 2 + 1];

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double n = fbmNoise(cx + dx, cz + dz, seed);
                double coveDist = Math.hypot(dx - 11.0, dz - 11.0);
                double coveCarve = Math.max(0.0, 1.0 - coveDist / 13.0) * 0.42;

                double normDist = Math.hypot(dx, dz) / (radius - 2.0);
                double islandShape = (1.0 - normDist) + n * 0.28 - coveCarve;
                if (islandShape <= -0.18) continue;

                double nwBoost = (dx < 2 && dz < 2)
                        ? Math.max(0.0, 1.0 - Math.hypot(dx + 10.0, dz + 10.0) / 18.0) * 6.5
                        : 0.0;

                int topY;
                if (islandShape > 0.0) {
                    topY = (int) Math.round(62.2 + Math.pow(islandShape, 0.82) * 7.5 + nwBoost);
                } else {
                    topY = (int) Math.round(61.5 + islandShape * 16.0);
                }
                topGrid[dx + radius][dz + radius] = topY;

                int baseBottom = 55;
                for (int y = baseBottom; y <= topY; y++) {
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    if (y <= 62 && topY < 62) {
                        if (y == topY) {
                            Block b = (topY >= 58 && random.nextFloat() < 0.14f)
                                    ? CORALS[random.nextInt(CORALS.length)]
                                    : (random.nextFloat() < 0.2f ? Blocks.GRAVEL : Blocks.SAND);
                            set(level, state, pos, b.defaultBlockState());
                        } else {
                            set(level, state, pos, Blocks.SANDSTONE.defaultBlockState());
                        }
                    } else if (y < topY - 2) {
                        set(level, state, pos, y < 60 ? Blocks.STONE.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState());
                    } else if (y < topY) {
                        set(level, state, pos, topY >= 69 ? Blocks.STONE.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState());
                    } else {
                        Block surface;
                        if (topY >= 70) {
                            surface = (random.nextFloat() < 0.35f) ? Blocks.MOSS_BLOCK : Blocks.ANDESITE;
                        } else if (topY >= 66) {
                            surface = (random.nextFloat() < 0.25f) ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                        } else {
                            surface = Blocks.SAND;
                        }
                        set(level, state, pos, surface.defaultBlockState());
                    }
                }

                for (int y = Math.max(63, topY + 1); y <= 78; y++) {
                    set(level, state, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
                if (topY >= 66 && topY <= 69 && random.nextFloat() < 0.18f) {
                    float roll = random.nextFloat();
                    Block flora = roll < 0.45f ? Blocks.SHORT_GRASS
                            : (roll < 0.70f ? Blocks.FERN
                            : (roll < 0.85f ? Blocks.POPPY : Blocks.BLUE_ORCHID));
                    set(level, state, cx + dx, topY + 1, cz + dz, flora.defaultBlockState());
                } else if (topY >= 65 && topY <= 68 && random.nextFloat() < 0.025f) {
                    set(level, state, cx + dx, topY + 1, cz + dz, Blocks.MELON.defaultBlockState());
                } else if (topY >= 58 && topY <= 60) {
                    setIfAir(level, state, new BlockPos(cx + dx, topY + 1, cz + dz),
                            random.nextFloat() < 0.2f ? Blocks.SEA_PICKLE.defaultBlockState() : Blocks.SEAGRASS.defaultBlockState());
                }
            }
        }

        for (int i = -6; i <= 6; i++) {
            double archY = 75.5 - (i * i) * 0.20;
            int iy = (int) Math.round(archY);
            for (int w = -1; w <= 1; w++) {
                set(level, state, cx - 12 + i, iy, cz - 8 + w, Blocks.SANDSTONE.defaultBlockState());
                set(level, state, cx - 12 + i, iy - 1, cz - 8 + w, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz <= 9) {
                    int px = cx - 2 + dx;
                    int pz = cz + 2 + dz;
                    set(level, state, px, 64, pz, Blocks.SANDSTONE.defaultBlockState());
                    set(level, state, px, 65, pz, Blocks.WATER.defaultBlockState());
                    set(level, state, px, 66, pz, Blocks.AIR.defaultBlockState());
                    set(level, state, px, 67, pz, Blocks.AIR.defaultBlockState());
                    if (dx * dx + dz * dz >= 6 && random.nextFloat() < 0.45f) {
                        set(level, state, px, 66, pz, Blocks.LILY_PAD.defaultBlockState());
                    }
                }
            }
        }
        int[][] caneSpots = {{cx - 6, cz + 2}, {cx + 2, cz + 2}, {cx - 2, cz + 6}, {cx - 2, cz - 2}};
        for (int[] s : caneSpots) {
            set(level, state, s[0], 65, s[1], Blocks.SAND.defaultBlockState());
            set(level, state, s[0], 66, s[1], Blocks.SUGAR_CANE.defaultBlockState());
            set(level, state, s[0], 67, s[1], Blocks.SUGAR_CANE.defaultBlockState());
        }

        int gx = cx - 9, gz = cz - 9;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz <= 16) {
                    set(level, state, gx + dx, 63, gz + dz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    for (int y = 64; y <= 67; y++) {
                        set(level, state, gx + dx, y, gz + dz, Blocks.AIR.defaultBlockState());
                    }
                    set(level, state, gx + dx, 68, gz + dz, Blocks.SANDSTONE.defaultBlockState());
                    set(level, state, gx + dx, 69, gz + dz, Blocks.STONE.defaultBlockState());
                }
            }
        }
        for (int step = 3; step <= 8; step++) {
            int tx = gx + step, tz = gz + step;
            for (int w = -1; w <= 1; w++) {
                set(level, state, tx + w, 63, tz, Blocks.COBBLESTONE.defaultBlockState());
                set(level, state, tx + w, 64, tz, Blocks.AIR.defaultBlockState());
                set(level, state, tx + w, 65, tz, Blocks.AIR.defaultBlockState());
                set(level, state, tx + w, 66, tz, Blocks.AIR.defaultBlockState());
                set(level, state, tx + w, 67, tz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
        }
        lantern(level, state, gx + 4, 66, gz + 4, true);
        lantern(level, state, gx - 2, 67, gz - 2, true);
        placeBarrel(level, state, gx - 2, 64, gz + 1, Direction.UP, 1, random);
        placeBarrel(level, state, gx + 1, 64, gz - 2, Direction.UP, 1, random);
        placeChest(level, state, gx - 2, 64, gz - 2, Direction.SOUTH, 1, true, random);

        int campX = cx + 6, campZ = cz - 9;
        fill(level, state, campX - 4, 62, campZ - 4, campX + 4, 63, campZ + 4, Blocks.SANDSTONE.defaultBlockState());
        fill(level, state, campX - 4, 64, campZ - 4, campX + 4, 64, campZ + 4, Blocks.SAND.defaultBlockState());
        fill(level, state, campX - 4, 65, campZ - 4, campX + 4, 69, campZ + 4, Blocks.AIR.defaultBlockState());
        for (int tx = -2; tx <= 2; tx++) {
            for (int tz = -2; tz <= 2; tz++) {
                int roofY = 67 + (Math.abs(tx) == 0 ? 1 : 0);
                Block wool = ((tx + tz) % 2 == 0) ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
                set(level, state, campX + tx, roofY, campZ + tz, wool.defaultBlockState());
            }
        }
        for (int[] corner : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            for (int y = 65; y <= 66; y++) {
                set(level, state, campX + corner[0], y, campZ + corner[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
        set(level, state, campX, 65, campZ - 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        placeChest(level, state, campX + 1, 65, campZ - 1, Direction.SOUTH, 1, false, random);
        placeBarrel(level, state, campX - 1, 65, campZ - 1, Direction.UP, 1, random);
        set(level, state, campX, 65, campZ + 3, Blocks.CAMPFIRE.defaultBlockState());
        set(level, state, campX - 2, 65, campZ + 3, pillar(Blocks.SPRUCE_LOG, Direction.Axis.X));
        set(level, state, campX + 2, 65, campZ + 3, pillar(Blocks.SPRUCE_LOG, Direction.Axis.Z));

        int pierX = cx + 9;
        for (int pz = cz + 6; pz <= cz + 23; pz++) {
            for (int px = pierX - 1; px <= pierX + 1; px++) {
                set(level, state, px, 63, pz, Blocks.OAK_PLANKS.defaultBlockState());
                set(level, state, px, 64, pz, Blocks.AIR.defaultBlockState());
            }
            if ((pz - cz) % 4 == 0) {
                for (int py = 57; py <= 64; py++) {
                    set(level, state, pierX - 1, py, pz, Blocks.OAK_LOG.defaultBlockState());
                    set(level, state, pierX + 1, py, pz, Blocks.OAK_LOG.defaultBlockState());
                }
                lantern(level, state, pierX - 1, 65, pz, false);
                lantern(level, state, pierX + 1, 65, pz, false);
            }
        }
        placeBarrel(level, state, pierX - 1, 64, cz + 22, Direction.UP, 1, random);
        placeMooredBoat(level, state, pierX + 4, cz + 20, false, 1, random);

        int[][] palmOffsets = {{-14, 6}, {-8, 16}, {14, -12}, {18, 2}, {2, -17}, {-18, -4}, {2, 14}};
        for (int i = 0; i < palmOffsets.length; i++) {
            int px = palmOffsets[i][0];
            int pz = palmOffsets[i][1];
            int gxIdx = px + radius;
            int gzIdx = pz + radius;
            int py = (gxIdx >= 0 && gxIdx < topGrid.length && gzIdx >= 0 && gzIdx < topGrid.length)
                    ? topGrid[gxIdx][gzIdx] : 64;
            if (py >= 63) {
                placeTallPalmTree(level, state, new BlockPos(cx + px, py + 1, cz + pz), random, 7 + random.nextInt(4), i % 2 == 0);
            }
        }

        return new BoundingBox(cx - radius - 4, 55, cz - radius - 4, cx + radius + 4, 96, cz + radius + 4);
    }

    public static BoundingBox buildCoconutIslet(ServerLevel level, RaftWorldState state, BlockPos center, RandomSource random) {
        int radius = 31;
        long seed = random.nextLong();
        int cx = center.getX();
        int cz = center.getZ();
        int[][] topGrid = new int[radius * 2 + 1][radius * 2 + 1];

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > radius) continue;

                double n = fbmNoise(cx + dx, cz + dz, seed);
                double lagoonDist = Math.hypot(dx, dz);
                boolean southChannel = dz > 5 && Math.abs(dx) <= 4;
                double ringProfile = Math.exp(-Math.pow((lagoonDist - 18.0) / 8.5, 2.0));
                if (southChannel) ringProfile *= 0.22;

                double westPeak = Math.max(0.0, 1.0 - Math.hypot(dx + 14.0, dz + 2.0) / 11.0) * 10.5;
                double eastPeak = Math.max(0.0, 1.0 - Math.hypot(dx - 15.0, dz - 1.0) / 10.5) * 9.0;

                double shape = ringProfile + n * 0.22 - (lagoonDist < 8.5 ? 0.55 : 0.0);
                if (shape < -0.35 && dist > 20) continue;

                int topY = (shape > 0.18)
                        ? (int) Math.round(62.0 + shape * 7.0 + westPeak + eastPeak)
                        : (int) Math.round(58.5 + Math.max(-0.2, shape) * 6.0);
                topGrid[dx + radius][dz + radius] = topY;

                for (int y = 55; y <= topY; y++) {
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    if (topY < 62) {
                        if (y == topY && random.nextFloat() < 0.20f) {
                            set(level, state, pos, CORALS[random.nextInt(CORALS.length)].defaultBlockState());
                        } else {
                            set(level, state, pos, y == topY ? Blocks.SAND.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState());
                        }
                    } else if (y < topY - 2) {
                        set(level, state, pos, y < 60 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState());
                    } else if (y < topY) {
                        set(level, state, pos, topY >= 68 ? Blocks.STONE.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState());
                    } else {
                        Block surf = topY >= 71 ? Blocks.MOSS_BLOCK
                                : (topY >= 65 ? Blocks.GRASS_BLOCK : Blocks.SAND);
                        set(level, state, pos, surf.defaultBlockState());
                    }
                }
                for (int y = Math.max(63, topY + 1); y <= 84; y++) {
                    set(level, state, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
                if (topY >= 65 && topY <= 72 && random.nextFloat() < 0.16f) {
                    set(level, state, cx + dx, topY + 1, cz + dz,
                            random.nextFloat() < 0.5f ? Blocks.FERN.defaultBlockState() : Blocks.SHORT_GRASS.defaultBlockState());
                } else if (topY >= 58 && topY <= 60) {
                    setIfAir(level, state, new BlockPos(cx + dx, topY + 1, cz + dz),
                            random.nextFloat() < 0.25f ? Blocks.SEA_PICKLE.defaultBlockState() : Blocks.SEAGRASS.defaultBlockState());
                }
            }
        }

        for (int step = 0; step <= 8; step++) {
            int wx = cx - 12 + step;
            int wy = 73 - step;
            set(level, state, wx, wy - 1, cz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            set(level, state, wx, wy - 1, cz - 1, Blocks.STONE.defaultBlockState());
            set(level, state, wx, wy - 1, cz + 1, Blocks.STONE.defaultBlockState());
            set(level, state, wx, wy, cz, Blocks.WATER.defaultBlockState());
            set(level, state, wx, wy + 1, cz, Blocks.AIR.defaultBlockState());
        }

        int bridgeZ = cz + 15;
        for (int bx = cx - 7; bx <= cx + 7; bx++) {
            int sag = (int) Math.round(Math.pow(Math.abs(bx - cx) / 7.0, 2.0) * 1.5);
            int by = 67 + sag;
            set(level, state, bx, by, bridgeZ, Blocks.SPRUCE_PLANKS.defaultBlockState());
            set(level, state, bx, by, bridgeZ - 1, slab(Blocks.SPRUCE_SLAB, false));
            set(level, state, bx, by, bridgeZ + 1, slab(Blocks.SPRUCE_SLAB, false));
            set(level, state, bx, by + 1, bridgeZ - 1, Blocks.OAK_FENCE.defaultBlockState());
            set(level, state, bx, by + 1, bridgeZ + 1, Blocks.OAK_FENCE.defaultBlockState());
            if (Math.abs(bx - cx) == 6) {
                for (int py = 61; py <= by + 3; py++) {
                    set(level, state, bx, py, bridgeZ - 2, Blocks.SPRUCE_LOG.defaultBlockState());
                    set(level, state, bx, py, bridgeZ + 2, Blocks.SPRUCE_LOG.defaultBlockState());
                }
                lantern(level, state, bx, by + 4, bridgeZ - 2, false);
                lantern(level, state, bx, by + 4, bridgeZ + 2, false);
            }
        }

        int tx = cx + 15, tz = cz + 1;
        int floorY = 73;
        fill(level, state, tx - 3, floorY - 4, tz - 3, tx + 3, floorY - 1, tz + 3, Blocks.STONE.defaultBlockState());
        for (int[] leg : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            fill(level, state, tx + leg[0], floorY, tz + leg[1], tx + leg[0], floorY + 4, tz + leg[1], Blocks.SPRUCE_LOG.defaultBlockState());
        }
        fill(level, state, tx - 3, floorY, tz - 3, tx + 3, floorY, tz + 3, Blocks.SPRUCE_PLANKS.defaultBlockState());
        fill(level, state, tx - 3, floorY + 1, tz - 3, tx + 3, floorY + 3, tz + 3, Blocks.AIR.defaultBlockState());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    setIfAir(level, state, new BlockPos(tx + dx, floorY + 1, tz + dz), Blocks.SPRUCE_FENCE.defaultBlockState());
                }
                set(level, state, tx + dx, floorY + 4, tz + dz,
                        (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? Blocks.BAMBOO_MOSAIC.defaultBlockState() : Blocks.OAK_SLAB.defaultBlockState());
            }
        }
        set(level, state, tx, floorY + 5, tz, Blocks.HAY_BLOCK.defaultBlockState());
        ladder(level, state, tx - 4, 68, floorY + 1, tz, Direction.WEST);
        fill(level, state, tx - 3, 68, tz, tx - 3, floorY, tz, Blocks.SPRUCE_LOG.defaultBlockState());
        lantern(level, state, tx, floorY + 3, tz, true);
        placeBarrel(level, state, tx + 2, floorY + 1, tz - 2, Direction.UP, 1, random);
        placeChest(level, state, tx + 2, floorY + 1, tz + 2, Direction.WEST, 1, true, random);

        int shX = cx, shZ = cz - 17;
        fill(level, state, shX - 2, 63, shZ - 2, shX + 2, 64, shZ + 2, Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
        fill(level, state, shX - 2, 65, shZ - 2, shX + 2, 69, shZ + 2, Blocks.AIR.defaultBlockState());
        for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            fill(level, state, shX + p[0], 65, shZ + p[1], shX + p[0], 67, shZ + p[1], Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            lantern(level, state, shX + p[0], 68, shZ + p[1], false);
        }
        placeChest(level, state, shX, 65, shZ, Direction.SOUTH, 1, false, random);

        int[][] palms = {{-18, -10}, {-20, 4}, {-12, 15}, {10, 16}, {20, 9}, {18, -10}, {8, -19}, {-7, -18}, {-16, -2}};
        for (int i = 0; i < palms.length; i++) {
            int px = palms[i][0], pz = palms[i][1];
            int gx = px + radius, gz = pz + radius;
            int py = (gx >= 0 && gx < topGrid.length && gz >= 0 && gz < topGrid.length) ? topGrid[gx][gz] : 64;
            if (py >= 63) {
                placeTallPalmTree(level, state, new BlockPos(cx + px, py + 1, cz + pz), random, 7 + random.nextInt(4), i % 3 == 0);
            }
        }

        return new BoundingBox(cx - radius - 4, 55, cz - radius - 4, cx + radius + 4, 96, cz + radius + 4);
    }

    public static BoundingBox buildLighthouseHarbor(ServerLevel level, RaftWorldState state, BlockPos center, RandomSource random) {
        int radius = 29;
        long seed = random.nextLong();
        int cx = center.getX();
        int cz = center.getZ();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double n = fbmNoise(cx + dx, cz + dz, seed);
                double harborCarve = Math.max(0.0, 1.0 - Math.hypot(dx - 16.0, dz - 8.0) / 11.0) * 0.50;
                double shape = 1.0 - Math.hypot(dx, dz) / (radius - 2.0) + n * 0.22 - harborCarve;
                if (shape <= -0.15) continue;

                int topY;
                if (shape > 0.25) {
                    topY = (int) Math.round(67.0 + Math.min(4.0, (shape - 0.25) * 8.0));
                } else if (shape > 0.0) {
                    topY = (int) Math.round(62.5 + shape * 18.0);
                } else {
                    topY = (int) Math.round(61.0 + shape * 18.0);
                }

                for (int y = 55; y <= topY; y++) {
                    BlockPos pos = new BlockPos(cx + dx, y, cz + dz);
                    if (topY < 62) {
                        set(level, state, pos, y == topY ? Blocks.SAND.defaultBlockState() : Blocks.ANDESITE.defaultBlockState());
                    } else if (y < topY - 1) {
                        set(level, state, pos, (y % 4 == 0) ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState());
                    } else if (y < topY) {
                        set(level, state, pos, topY >= 67 ? Blocks.DIRT.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState());
                    } else {
                        Block surf = topY >= 67 ? (random.nextFloat() < 0.2f ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK) : Blocks.SAND;
                        set(level, state, pos, surf.defaultBlockState());
                    }
                }
                for (int y = Math.max(63, topY + 1); y <= 98; y++) {
                    set(level, state, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        fill(level, state, cx - 12, 68, cz - 14, cx + 12, 69, cz + 9, Blocks.STONE_BRICKS.defaultBlockState());
        fill(level, state, cx - 11, 70, cz - 13, cx + 11, 70, cz + 8, Blocks.GRASS_BLOCK.defaultBlockState());
        fill(level, state, cx - 10, 70, cz - 7, cx + 8, 70, cz + 4, Blocks.COBBLESTONE.defaultBlockState());
        fill(level, state, cx - 11, 71, cz - 13, cx + 11, 78, cz + 8, Blocks.AIR.defaultBlockState());

        int lx = cx - 5, lz = cz - 1;
        for (int y = 71; y <= 74; y++) {
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 5.4) {
                        if (d >= 3.8) {
                            Block b = (y == 71 || random.nextFloat() < 0.35f) ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS;
                            set(level, state, lx + dx, y, lz + dz, b.defaultBlockState());
                        } else {
                            set(level, state, lx + dx, y, lz + dz, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        fill(level, state, lx + 4, 71, lz - 1, lx + 5, 73, lz + 1, Blocks.AIR.defaultBlockState());
        set(level, state, lx + 5, 74, lz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());

        for (int y = 75; y <= 92; y++) {
            double outerR = 4.6 - (y - 75) * 0.06;
            double innerR = outerR - 1.3;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= outerR && d >= innerR) {
                        double theta = Math.atan2(dz, dx) + Math.PI;
                        int stripe = (int) Math.floor((theta / (Math.PI * 2.0) * 6.0) + y * 0.35);
                        Block b = (stripe % 2 == 0) ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE;
                        if (y % 5 == 0 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && d >= outerR - 1.2) {
                            b = Blocks.IRON_BARS;
                        }
                        set(level, state, lx + dx, y, lz + dz, b.defaultBlockState());
                    } else if (d < innerR) {
                        set(level, state, lx + dx, y, lz + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
            set(level, state, lx, y, lz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            double sa = (y - 71) * 0.65;
            for (double rr = 1.1; rr <= 2.3; rr += 0.6) {
                int sx = lx + (int) Math.round(Math.cos(sa) * rr);
                int sz = lz + (int) Math.round(Math.sin(sa) * rr);
                set(level, state, sx, y, sz, Blocks.OAK_PLANKS.defaultBlockState());
            }
            if (y % 4 == 0) {
                lantern(level, state, lx + 1, y, lz, true);
            }
        }

        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 5.2) {
                    set(level, state, lx + dx, 93, lz + dz,
                            d >= 4.2 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
                    if (d >= 4.3) {
                        set(level, state, lx + dx, 94, lz + dz, Blocks.IRON_BARS.defaultBlockState());
                    }
                }
            }
        }
        for (int y = 94; y <= 97; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 1.5) {
                        set(level, state, lx + dx, y, lz + dz,
                                (y == 95 || y == 96) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.GLOWSTONE.defaultBlockState());
                    } else if (d >= 2.5 && d <= 3.3) {
                        boolean cornerPillar = Math.abs(dx) >= 2 && Math.abs(dz) >= 2;
                        set(level, state, lx + dx, y, lz + dz,
                                cornerPillar ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.GLASS.defaultBlockState());
                    }
                }
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 3.5) set(level, state, lx + dx, 98, lz + dz, Blocks.OXIDIZED_COPPER.defaultBlockState());
                if (d <= 2.3) set(level, state, lx + dx, 99, lz + dz, Blocks.WARPED_PLANKS.defaultBlockState());
                if (d <= 1.2) set(level, state, lx + dx, 100, lz + dz, Blocks.COPPER_BLOCK.defaultBlockState());
            }
        }
        set(level, state, lx, 101, lz, Blocks.LIGHTNING_ROD.defaultBlockState());
        placeChest(level, state, lx + 2, 94, lz, Direction.WEST, 2, true, random);

        int kx = cx + 5, kz = cz - 8;
        fill(level, state, kx - 4, 70, kz - 3, kx + 4, 70, kz + 3, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int y = 71; y <= 74; y++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 3;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 3;
                    if (wall) {
                        Block b = corner ? Blocks.SPRUCE_LOG : (y <= 72 ? Blocks.STONE_BRICKS : Blocks.WHITE_CONCRETE);
                        if (!corner && y == 72 && (dx == 0 || dz == 0)) b = Blocks.GLASS_PANE;
                        set(level, state, kx + dx, y, kz + dz, b.defaultBlockState());
                    } else {
                        set(level, state, kx + dx, y, kz + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        fill(level, state, kx, 71, kz + 3, kx, 72, kz + 3, Blocks.AIR.defaultBlockState());
        lantern(level, state, kx + 1, 73, kz + 4, true);
        for (int row = 0; row <= 3; row++) {
            for (int dx = -5; dx <= 5; dx++) {
                set(level, state, kx + dx, 75 + row, kz - 4 + row, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
                set(level, state, kx + dx, 75 + row, kz + 4 - row, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
                if (row == 3) {
                    set(level, state, kx + dx, 78, kz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                }
            }
        }
        fill(level, state, kx - 4, 71, kz - 2, kx - 4, 79, kz - 2, Blocks.BRICKS.defaultBlockState());
        set(level, state, kx - 4, 80, kz - 2, Blocks.CAMPFIRE.defaultBlockState());
        set(level, state, kx - 3, 71, kz - 2, Blocks.FURNACE.defaultBlockState());
        set(level, state, kx - 2, 71, kz - 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, state, kx + 3, 71, kz - 2, Blocks.BOOKSHELF.defaultBlockState());
        set(level, state, kx + 3, 72, kz - 2, Blocks.BOOKSHELF.defaultBlockState());
        placeChest(level, state, kx + 2, 71, kz - 2, Direction.SOUTH, 2, false, random);
        placeBarrel(level, state, kx + 3, 71, kz + 2, Direction.UP, 2, random);

        for (int step = 0; step <= 7; step++) {
            int sx = cx + 9 + step;
            int sy = 70 - step;
            fill(level, state, sx, sy - 2, cz + 1, sx, sy - 1, cz + 3, Blocks.STONE_BRICKS.defaultBlockState());
            fill(level, state, sx, sy, cz + 1, sx, sy, cz + 3, stairs(Blocks.COBBLESTONE_STAIRS, Direction.WEST, false));
            fill(level, state, sx, sy + 1, cz + 1, sx, sy + 4, cz + 3, Blocks.AIR.defaultBlockState());
        }
        for (int px = cx + 17; px <= cx + 32; px++) {
            for (int pz = cz + 1; pz <= cz + 4; pz++) {
                set(level, state, px, 63, pz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                set(level, state, px, 64, pz, Blocks.AIR.defaultBlockState());
            }
            if ((px - cx) % 4 == 0) {
                fill(level, state, px, 56, cz + 1, px, 64, cz + 1, Blocks.SPRUCE_LOG.defaultBlockState());
                fill(level, state, px, 56, cz + 4, px, 64, cz + 4, Blocks.SPRUCE_LOG.defaultBlockState());
                lantern(level, state, px, 65, cz + 1, false);
            }
        }
        placeHarborSloop(level, state, cx + 25, cz + 11, random);

        int scX = cx - 12, scZ = cz + 12;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz <= 9) {
                    set(level, state, scX + dx, 62, scZ + dz, Blocks.COBBLESTONE.defaultBlockState());
                    fill(level, state, scX + dx, 63, scZ + dz, scX + dx, 65, scZ + dz, Blocks.AIR.defaultBlockState());
                    set(level, state, scX + dx, 66, scZ + dz, Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        lantern(level, state, scX, 65, scZ, true);
        placeChest(level, state, scX, 63, scZ, Direction.SOUTH, 2, true, random);

        int[][] coastalPalms = {{12, -16}, {-18, -11}, {-16, 14}, {8, 16}};
        for (int i = 0; i < coastalPalms.length; i++) {
            int px = cx + coastalPalms[i][0];
            int pz = cz + coastalPalms[i][1];
            int surfY = findTopGroundY(level, px, pz);
            if (surfY >= 63) {
                placeTallPalmTree(level, state, new BlockPos(px, surfY + 1, pz), random, 8 + random.nextInt(3), i == 1);
            }
        }

        return new BoundingBox(cx - radius - 4, 55, cz - radius - 4, cx + 36, 103, cz + radius + 4);
    }

    private static void placeHarborSloop(ServerLevel level, RaftWorldState state, int cx, int cz, RandomSource random) {
        for (int x = -8; x <= 9; x++) {
            int halfW = (Math.abs(x) <= 3) ? 3 : (Math.abs(x) <= 6 ? 2 : 1);
            for (int z = -halfW; z <= halfW; z++) {
                boolean rim = Math.abs(z) == halfW || x <= -7 || x >= 8;
                set(level, state, cx + x, 61, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(level, state, cx + x, 62, cz + z, rim ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState());
                if (rim) {
                    set(level, state, cx + x, 63, cz + z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    set(level, state, cx + x, 64, cz + z, Blocks.OAK_FENCE.defaultBlockState());
                } else {
                    set(level, state, cx + x, 63, cz + z, Blocks.AIR.defaultBlockState());
                    set(level, state, cx + x, 64, cz + z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int bx = 10; bx <= 13; bx++) {
            set(level, state, cx + bx, 64, cz, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        fill(level, state, cx, 63, cz, cx, 76, cz, Blocks.SPRUCE_LOG.defaultBlockState());
        for (int y = 66; y <= 74; y++) {
            int w = (y >= 72) ? 2 : (y >= 68 ? 3 : 2);
            for (int z = -w; z <= w; z++) {
                int curveX = (Math.abs(z) <= 1) ? cx + 1 : cx;
                set(level, state, curveX, y, cz + z, (y % 3 == 0 ? Blocks.LIGHT_BLUE_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
            }
        }
        lantern(level, state, cx - 7, 65, cz, false);
        placeBarrel(level, state, cx - 4, 63, cz + 1, Direction.UP, 2, random);
        placeChest(level, state, cx - 4, 63, cz - 1, Direction.EAST, 2, false, random);
    }
}
