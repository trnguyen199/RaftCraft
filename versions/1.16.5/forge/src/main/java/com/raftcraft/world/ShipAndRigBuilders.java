package com.raftcraft.world;

import com.raftcraft.entity.DeepGuardianBossEntity;
import com.raftcraft.registry.ModEntities;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.MutableBoundingBox;

import static com.raftcraft.world.StructureHelper.*;

/**
 * Large-scale builders for Tier 2 Grand Pirate Galleon Shipwreck and Tier 3 Colossal Sea Rig Citadel.
 */
public final class ShipAndRigBuilders {
    private ShipAndRigBuilders() {}

    public static MutableBoundingBox buildPirateShipwreck(ServerWorld level, RaftWorldState state, BlockPos center, Random random) {
        int cx = center.getX();
        int cz = center.getZ();
        long seed = random.nextLong();

        int reefR = 28;
        for (int dx = -reefR; dx <= reefR; dx++) {
            for (int dz = -22; dz <= 22; dz++) {
                double ellip = Math.hypot(dx / 27.0, dz / 21.0);
                double n = fbmNoise(cx + dx, cz + dz, seed);
                double h = (1.0 - ellip) + n * 0.28;
                if (h <= 0.0) continue;

                int topY = (int) Math.round(57.5 + h * 5.8);
                if (dx > 8 && dz < -5 && h > 0.35) {
                    topY = Math.max(topY, 63 + (int) Math.round((h - 0.35) * 4.0));
                }
                for (int y = 55; y <= topY; y++) {
                    Block b;
                    if (y < topY) {
                        b = (y < 59) ? Blocks.STONE : Blocks.SANDSTONE;
                    } else if (topY >= 62) {
                        b = (random.nextFloat() < 0.25f) ? Blocks.MOSSY_COBBLESTONE : Blocks.SAND;
                    } else {
                        b = (random.nextFloat() < 0.18f) ? Blocks.BRAIN_CORAL_BLOCK : Blocks.SAND;
                    }
                    set(level, state, cx + dx, y, cz + dz, b.defaultBlockState());
                }
                for (int y = Math.max(63, topY + 1); y <= 98; y++) {
                    set(level, state, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        for (int x = -22; x <= 22; x++) {
            int halfW;
            if (x < -17) {
                halfW = 4 + (x + 22) / 2;
            } else if (x <= 7) {
                halfW = 7;
            } else {
                double t = (x - 7) / 15.0;
                halfW = Math.max(1, (int) Math.round(7.0 * (1.0 - t * t)));
            }

            int sheer = (x > 10) ? (x - 10) / 4 : (x < -11 ? (-11 - x) / 4 : 0);
            int keelY = (x > 16) ? 59 + (x - 16) / 2 : (x < -18 ? 59 + (-18 - x) / 2 : 58);
            int gunwaleY = 69 + sheer;

            for (int y = keelY; y <= gunwaleY; y++) {
                int depthBelowDeck = Math.max(0, 66 - y);
                int layerHalfW = Math.max(1, halfW - depthBelowDeck / 2);

                for (int z = -layerHalfW; z <= layerHalfW; z++) {
                    boolean outerShell = (Math.abs(z) == layerHalfW) || (x == -22) || (x == 22) || (y == keelY);
                    boolean breach = (z >= layerHalfW - 1 && x >= 9 && x <= 13 && y >= 63 && y <= 66);
                    if (breach) {
                        set(level, state, cx + x, y, cz + z, Blocks.AIR.defaultBlockState());
                        continue;
                    }

                    if (outerShell) {
                        Block hullBlock;
                        if (y == keelY || y == 68 || y == 65) {
                            hullBlock = Blocks.STRIPPED_DARK_OAK_LOG;
                        } else if (y == gunwaleY) {
                            hullBlock = Blocks.DARK_OAK_PLANKS;
                        } else {
                            hullBlock = ((x + y) % 5 == 0) ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS;
                        }
                        set(level, state, cx + x, y, cz + z, hullBlock.defaultBlockState());
                    } else if (y == 61) {
                        set(level, state, cx + x, y, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                    } else if (y == 67 && x >= -11 && x <= 13) {
                        boolean hatch = (x >= -1 && x <= 2 && Math.abs(z) <= 1);
                        set(level, state, cx + x, y, cz + z,
                                hatch ? Blocks.AIR.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                    } else {
                        set(level, state, cx + x, y, cz + z, Blocks.AIR.defaultBlockState());
                    }
                }
            }

            for (int z = -halfW; z <= halfW; z++) {
                if (Math.abs(z) == halfW || x == -22 || x == 22) {
                    boolean gap = (x >= 9 && x <= 13 && z > 0);
                    if (!gap) {
                        set(level, state, cx + x, gunwaleY + 1, cz + z,
                                (x % 2 == 0) ? Blocks.DARK_OAK_FENCE.defaultBlockState() : slab(Blocks.DARK_OAK_SLAB, false));
                    }
                }
            }
        }

        for (int x = -23; x <= 23; x++) {
            set(level, state, cx + x, 57, cz, Blocks.DARK_OAK_LOG.defaultBlockState());
        }
        fill(level, state, cx - 23, 58, cz, cx - 23, 66, cz, Blocks.DARK_OAK_PLANKS.defaultBlockState());

        for (int step = 0; step <= 4; step++) {
            set(level, state, cx + 11, 63 - step / 2, cz + 6 + step, Blocks.SPRUCE_PLANKS.defaultBlockState());
            set(level, state, cx + 10, 63 - step / 2, cz + 6 + step, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }

        for (int x = -14; x <= 12; x += 4) {
            for (int z = -4; z <= 4; z++) {
                set(level, state, cx + x, 66, cz + z, pillar(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
            }
            lantern(level, state, cx + x, 65, cz, true);
        }
        for (int s = 0; s <= 5; s++) {
            set(level, state, cx - 1 + s, 62 + s, cz, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
            set(level, state, cx - 1 + s, 62 + s, cz + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        }
        placeBarrel(level, state, cx - 10, 62, cz - 3, Direction.UP, 2, random);
        placeBarrel(level, state, cx - 9, 62, cz - 3, Direction.UP, 2, random);
        placeBarrel(level, state, cx - 10, 63, cz - 3, Direction.UP, 2, random);
        placeBarrel(level, state, cx + 6, 62, cz - 3, Direction.UP, 2, random);
        placeBarrel(level, state, cx + 7, 62, cz - 3, Direction.UP, 2, random);
        set(level, state, cx - 12, 62, cz + 3, Blocks.HAY_BLOCK.defaultBlockState());
        set(level, state, cx - 11, 62, cz + 3, Blocks.HAY_BLOCK.defaultBlockState());
        placeChest(level, state, cx - 13, 62, cz, Direction.EAST, 2, true, random);
        placeChest(level, state, cx + 8, 62, cz + 2, Direction.WEST, 2, false, random);

        for (int canX : new int[]{-8, -3, 2, 7}) {
            set(level, state, cx + canX, 68, cz - 5, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            set(level, state, cx + canX, 68, cz - 6, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            set(level, state, cx + canX, 68, cz - 7, Blocks.IRON_BLOCK.defaultBlockState());
            set(level, state, cx + canX, 68, cz + 5, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            set(level, state, cx + canX, 68, cz + 6, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            set(level, state, cx + canX, 68, cz + 7, Blocks.IRON_BLOCK.defaultBlockState());
        }
        for (int z = -2; z <= 2; z++) {
            set(level, state, cx - 2, 68, cz + z, Blocks.OAK_FENCE.defaultBlockState());
            set(level, state, cx + 3, 68, cz + z, Blocks.OAK_FENCE.defaultBlockState());
        }

        for (int x = 13; x <= 21; x++) {
            double t = (x - 7) / 15.0;
            int halfW = Math.max(1, (int) Math.round(7.0 * (1.0 - t * t)));
            for (int z = -halfW + 1; z <= halfW - 1; z++) {
                set(level, state, cx + x, 70, cz + z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int s = 0; s <= 2; s++) {
            set(level, state, cx + 11 + s, 68 + s, cz - 3, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
            set(level, state, cx + 11 + s, 68 + s, cz + 3, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
        }
        set(level, state, cx + 16, 71, cz, Blocks.ANVIL.defaultBlockState());
        placeChest(level, state, cx + 18, 71, cz, Direction.WEST, 2, false, random);
        for (int bx = 21; bx <= 31; bx++) {
            int by = 70 + (bx - 21) / 2;
            set(level, state, cx + bx, by, cz, pillar(Blocks.SPRUCE_LOG, Direction.Axis.X));
            set(level, state, cx + bx, by - 1, cz, Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        lantern(level, state, cx + 31, 74, cz, true);
        for (int bx = 20; bx <= 29; bx++) {
            int maxH = 74 + (29 - bx);
            int minH = 71 + (bx - 20) / 2;
            for (int by = minH; by <= maxH; by++) {
                set(level, state, cx + bx, by, cz, Blocks.WHITE_WOOL.defaultBlockState());
            }
        }
        for (int ay = 62; ay <= 70; ay++) {
            set(level, state, cx + 20, ay, cz + 3, Blocks.CHAIN.defaultBlockState());
        }
        fill(level, state, cx + 19, 61, cz + 3, cx + 21, 61, cz + 3, Blocks.IRON_BLOCK.defaultBlockState());

        for (int x = -21; x <= -12; x++) {
            int halfW = (x < -17) ? 4 + (x + 22) / 2 : 6;
            for (int z = -halfW + 1; z <= halfW - 1; z++) {
                set(level, state, cx + x, 67, cz + z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = 68; y <= 71; y++) {
                    set(level, state, cx + x, y, cz + z, Blocks.AIR.defaultBlockState());
                }
                set(level, state, cx + x, 72, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(level, state, cx + x, 73, cz + z, Blocks.AIR.defaultBlockState());
            }
        }
        for (int z = -5; z <= 5; z++) {
            for (int y = 68; y <= 71; y++) {
                boolean door = Math.abs(z) <= 1 && y <= 70;
                boolean win = Math.abs(z) == 3 && y == 69;
                if (door) {
                    set(level, state, cx - 12, y, cz + z, Blocks.AIR.defaultBlockState());
                } else if (win) {
                    set(level, state, cx - 12, y, cz + z, Blocks.YELLOW_STAINED_GLASS.defaultBlockState());
                } else {
                    set(level, state, cx - 12, y, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                }
            }
        }
        for (int z = -3; z <= 3; z++) {
            set(level, state, cx - 22, 68, cz + z, Blocks.GOLD_BLOCK.defaultBlockState());
            set(level, state, cx - 22, 69, cz + z,
                    (Math.abs(z) % 2 == 0) ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : Blocks.YELLOW_STAINED_GLASS.defaultBlockState());
            set(level, state, cx - 22, 70, cz + z, Blocks.YELLOW_STAINED_GLASS.defaultBlockState());
            set(level, state, cx - 22, 71, cz + z, Blocks.GOLD_BLOCK.defaultBlockState());
            set(level, state, cx - 22, 72, cz + z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        lantern(level, state, cx - 23, 71, cz - 3, true);
        lantern(level, state, cx - 23, 71, cz + 3, true);
        lantern(level, state, cx - 23, 73, cz, false);

        fill(level, state, cx - 19, 68, cz - 1, cx - 14, 68, cz + 1, Blocks.RED_CARPET.defaultBlockState());
        set(level, state, cx - 19, 68, cz - 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, state, cx - 19, 69, cz - 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, state, cx - 18, 68, cz - 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, state, cx - 16, 68, cz, Blocks.CRAFTING_TABLE.defaultBlockState());
        lantern(level, state, cx - 16, 69, cz, false);
        lantern(level, state, cx - 16, 71, cz, true);
        placeChest(level, state, cx - 20, 68, cz, Direction.EAST, 2, true, random);
        placeBarrel(level, state, cx - 20, 68, cz + 2, Direction.UP, 2, random);

        for (int s = 0; s <= 4; s++) {
            set(level, state, cx - 8 - s, 68 + s, cz - 4, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
            set(level, state, cx - 8 - s, 68 + s, cz + 4, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        }
        for (int x = -22; x <= -12; x++) {
            int halfW = (x < -17) ? 4 + (x + 22) / 2 : 6;
            set(level, state, cx + x, 73, cz - halfW + 1, Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(level, state, cx + x, 73, cz + halfW - 1, Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        set(level, state, cx - 13, 73, cz, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(level, state, cx - 13, 74, cz, Blocks.OAK_FENCE.defaultBlockState());
        set(level, state, cx - 13, 74, cz - 1, Blocks.OAK_TRAPDOOR.defaultBlockState());
        set(level, state, cx - 13, 74, cz + 1, Blocks.OAK_TRAPDOOR.defaultBlockState());
        set(level, state, cx - 13, 75, cz, Blocks.BELL.defaultBlockState());

        buildShipMast(level, state, cx, cz, 62, 97, 84, 7, 10, true, false);
        buildShipMast(level, state, cx + 11, cz, 67, 91, 82, 5, 8, false, true);
        buildShipMast(level, state, cx - 16, cz, 72, 90, 82, 4, 7, false, false);

        return new MutableBoundingBox(cx - reefR - 2, 55, cz - 24, cx + 33, 99, cz + 24);
    }

    private static void buildShipMast(ServerWorld level, RaftWorldState state, int mx, int cz,
                                      int baseY, int topY, int nestY, int sailHalfW, int mainSailH,
                                      boolean flag, boolean foreMast) {
        for (int y = baseY; y <= topY; y++) {
            set(level, state, mx, y, cz, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        ladder(level, state, mx - 1, Math.max(68, baseY + 1), nestY, cz, Direction.WEST);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                set(level, state, mx + dx, nestY, cz + dz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    set(level, state, mx + dx, nestY + 1, cz + dz, Blocks.OAK_FENCE.defaultBlockState());
                }
            }
        }
        lantern(level, state, mx + 2, nestY + 2, cz, false);

        int lowerTop = nestY - 2;
        int lowerBot = lowerTop - mainSailH;
        for (int z = -sailHalfW; z <= sailHalfW; z++) {
            set(level, state, mx + 1, lowerTop, cz + z, pillar(Blocks.SPRUCE_LOG, Direction.Axis.Z));
            for (int y = lowerBot; y < lowerTop; y++) {
                double vy = Math.sin(((double) (y - lowerBot) / mainSailH) * Math.PI);
                double hz = Math.cos(((double) z / (sailHalfW + 1.0)) * (Math.PI * 0.5));
                int billow = (int) Math.round(vy * hz * 2.3);
                Block wool = (Math.abs(z) % 2 == 0) ? Blocks.WHITE_WOOL : Blocks.RED_WOOL;
                set(level, state, mx + 1 + billow, y, cz + z, wool.defaultBlockState());
            }
        }

        int upperTop = topY - 4;
        int upperBot = nestY + 2;
        int topHalfW = Math.max(3, sailHalfW - 2);
        if (upperTop > upperBot + 2) {
            for (int z = -topHalfW; z <= topHalfW; z++) {
                set(level, state, mx + 1, upperTop, cz + z, pillar(Blocks.SPRUCE_LOG, Direction.Axis.Z));
                for (int y = upperBot; y < upperTop; y++) {
                    double vy = Math.sin(((double) (y - upperBot) / (upperTop - upperBot)) * Math.PI);
                    int billow = (int) Math.round(vy * 1.4);
                    Block wool = (y % 2 == 0) ? Blocks.WHITE_WOOL : (foreMast ? Blocks.RED_WOOL : Blocks.LIGHT_GRAY_WOOL);
                    set(level, state, mx + 1 + billow, y, cz + z, wool.defaultBlockState());
                }
            }
        }

        for (int step = 0; step <= 8; step++) {
            int ry = nestY - step * 2;
            int rz = 2 + step / 2;
            if (ry >= 70 && rz <= 6) {
                set(level, state, mx, ry, cz - rz, Blocks.CHAIN.defaultBlockState());
                set(level, state, mx, ry, cz + rz, Blocks.CHAIN.defaultBlockState());
            }
        }

        if (flag) {
            for (int fx = 1; fx <= 6; fx++) {
                set(level, state, mx - fx, topY, cz, Blocks.BLACK_WOOL.defaultBlockState());
                if (fx <= 4) {
                    set(level, state, mx - fx, topY - 1, cz,
                            (fx == 2 || fx == 3) ? Blocks.WHITE_WOOL.defaultBlockState() : Blocks.BLACK_WOOL.defaultBlockState());
                }
                if (fx <= 2) {
                    set(level, state, mx - fx, topY - 2, cz, Blocks.BLACK_WOOL.defaultBlockState());
                }
            }
        }
    }

    public static MutableBoundingBox buildSeaRigBoss(ServerWorld level, RaftWorldState state, BlockPos center, Random random) {
        int cx = center.getX();
        int cz = center.getZ();

        for (int dx = -27; dx <= 27; dx++) {
            for (int dz = -27; dz <= 27; dz++) {
                for (int y = 63; y <= 98; y++) {
                    set(level, state, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        int[] legCoords = {-16, 16};
        for (int lx : legCoords) {
            for (int lz : legCoords) {
                for (int y = 50; y <= 76; y++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                            boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                            Block b;
                            if (corner) {
                                b = (y % 4 == 0) ? Blocks.CUT_RED_SANDSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                            } else if (edge) {
                                b = (y == 62 || y == 70) ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE;
                            } else {
                                b = Blocks.PRISMARINE_BRICKS;
                            }
                            set(level, state, cx + lx + dx, y, cz + lz + dz, b.defaultBlockState());
                        }
                    }
                }
                fill(level, state, cx + lx - 1, 77, cz + lz - 1, cx + lx + 1, 77, cz + lz + 1, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                set(level, state, cx + lx, 78, cz + lz, Blocks.SEA_LANTERN.defaultBlockState());
                set(level, state, cx + lx, 79, cz + lz, Blocks.END_ROD.defaultBlockState());
            }
        }

        for (int i = -15; i <= 15; i++) {
            set(level, state, cx + i, 66, cz - 16, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            set(level, state, cx + i, 66, cz + 16, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            set(level, state, cx - 16, 66, cz + i, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            set(level, state, cx + 16, 66, cz + i, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            if (Math.abs(i) % 4 == 0) {
                for (int py = 67; py <= 69; py++) {
                    set(level, state, cx + i, py, cz - 16, Blocks.IRON_BARS.defaultBlockState());
                    set(level, state, cx + i, py, cz + 16, Blocks.IRON_BARS.defaultBlockState());
                    set(level, state, cx - 16, py, cz + i, Blocks.IRON_BARS.defaultBlockState());
                    set(level, state, cx + 16, py, cz + i, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }

        fill(level, state, cx - 9, 62, cz + 16, cx + 9, 63, cz + 25, Blocks.DARK_PRISMARINE.defaultBlockState());
        for (int x = -8; x <= 8; x++) {
            set(level, state, cx + x, 63, cz + 25, (Math.abs(x) % 2 == 0) ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState());
            if (Math.abs(x) == 8) {
                lantern(level, state, cx + x, 64, cz + 25, false);
            }
        }
        placeBarrel(level, state, cx - 7, 64, cz + 22, Direction.UP, 3, random);
        placeBarrel(level, state, cx - 6, 64, cz + 22, Direction.UP, 3, random);
        placeChest(level, state, cx - 5, 64, cz + 18, Direction.SOUTH, 3, false, random);

        for (int s = 0; s <= 6; s++) {
            for (int sx = -2; sx <= 2; sx++) {
                set(level, state, cx + sx, 64 + s, cz + 21 - s, stairs(Blocks.PRISMARINE_BRICK_STAIRS, Direction.NORTH, false));
                fill(level, state, cx + sx, 65 + s, cz + 21 - s, cx + sx, 71, cz + 21 - s, Blocks.AIR.defaultBlockState());
            }
            set(level, state, cx - 3, 64 + s, cz + 21 - s, Blocks.DARK_PRISMARINE.defaultBlockState());
            set(level, state, cx + 3, 64 + s, cz + 21 - s, Blocks.DARK_PRISMARINE.defaultBlockState());
        }
        placeMooredBoat(level, state, cx + 14, cz + 23, true, 3, random);

        for (int dx = -20; dx <= 20; dx++) {
            for (int dz = -20; dz <= 20; dz++) {
                boolean rim = Math.abs(dx) == 20 || Math.abs(dz) == 20;
                boolean innerHazard = (Math.abs(dx) == 19 || Math.abs(dz) == 19) && !rim;
                boolean stairCut = Math.abs(dx) <= 2 && dz >= 15 && dz <= 20;
                if (stairCut) continue;

                Block deckBlock;
                if (rim) {
                    deckBlock = Blocks.POLISHED_BLACKSTONE_BRICKS;
                } else if (innerHazard) {
                    deckBlock = ((dx + dz) % 2 == 0) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE;
                } else if (Math.hypot(dx, dz - 3) <= 10.5) {
                    double d = Math.hypot(dx, dz - 3);
                    if (d <= 2.2) deckBlock = Blocks.SEA_LANTERN;
                    else if (Math.abs(d - 9.5) <= 0.9) deckBlock = Blocks.PRISMARINE_BRICKS;
                    else deckBlock = ((dx + dz) % 2 == 0) ? Blocks.PRISMARINE_BRICKS : Blocks.DARK_PRISMARINE;
                } else {
                    deckBlock = ((dx + dz) % 4 == 0) ? Blocks.PRISMARINE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
                }
                set(level, state, cx + dx, 70, cz + dz, deckBlock.defaultBlockState());

                if (Math.abs(dx) % 8 == 0 || Math.abs(dz) % 8 == 0) {
                    set(level, state, cx + dx, 69, cz + dz, Blocks.DARK_PRISMARINE.defaultBlockState());
                }

                if (rim && !(Math.abs(dx) <= 3 && dz == 20)) {
                    set(level, state, cx + dx, 71, cz + dz, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }

        for (int[] ob : new int[][]{{-9, -5}, {9, -5}, {-9, 11}, {9, 11}}) {
            int ox = cx + ob[0], oz = cz + ob[1];
            fill(level, state, ox - 1, 71, oz - 1, ox + 1, 71, oz + 1, Blocks.DARK_PRISMARINE.defaultBlockState());
            for (int y = 72; y <= 78; y++) {
                set(level, state, ox, y, oz, (y % 3 == 0 ? Blocks.CUT_RED_SANDSTONE : Blocks.PRISMARINE_BRICKS).defaultBlockState());
            }
            set(level, state, ox, 79, oz, Blocks.SEA_LANTERN.defaultBlockState());
            set(level, state, ox, 80, oz, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        }

        int labX1 = cx - 18, labX2 = cx - 9, labZ1 = cz - 18, labZ2 = cz - 9;
        for (int y = 71; y <= 80; y++) {
            for (int x = labX1; x <= labX2; x++) {
                for (int z = labZ1; z <= labZ2; z++) {
                    boolean wall = (x == labX1 || x == labX2 || z == labZ1 || z == labZ2);
                    boolean floor2 = (y == 75);
                    boolean roof = (y == 80);
                    if (roof) {
                        set(level, state, x, y, z, Blocks.DARK_PRISMARINE.defaultBlockState());
                    } else if (floor2) {
                        set(level, state, x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                    } else if (wall) {
                        boolean door = (x == labX2 && z >= cz - 14 && z <= cz - 13 && y <= 73);
                        boolean glass = (y == 72 || y == 73 || y == 77 || y == 78) && !door
                                && (x > labX1 + 1 && x < labX2 - 1 || z > labZ1 + 1 && z < labZ2 - 1);
                        if (door) {
                            set(level, state, x, y, z, Blocks.AIR.defaultBlockState());
                        } else if (glass) {
                            set(level, state, x, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                        } else {
                            set(level, state, x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                        }
                    } else {
                        set(level, state, x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        ladder(level, state, labX1 + 1, 71, 80, labZ1 + 1, Direction.EAST);
        set(level, state, labX1 + 1, 75, labZ1 + 1, Blocks.AIR.defaultBlockState());
        set(level, state, labX1 + 1, 80, labZ1 + 1, Blocks.AIR.defaultBlockState());
        set(level, state, labX1 + 3, 71, labZ1 + 1, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, state, labX1 + 4, 71, labZ1 + 1, Blocks.ANVIL.defaultBlockState());
        set(level, state, labX1 + 5, 71, labZ1 + 1, Blocks.BREWING_STAND.defaultBlockState());
        set(level, state, labX1 + 6, 71, labZ1 + 1, Blocks.BOOKSHELF.defaultBlockState());
        placeChest(level, state, labX1 + 2, 76, labZ1 + 2, Direction.SOUTH, 3, true, random);
        fill(level, state, cx - 13, 81, cz - 13, cx - 13, 86, cz - 13, Blocks.BLACKSTONE_WALL.defaultBlockState());
        fill(level, state, cx - 15, 84, cz - 13, cx - 11, 84, cz - 13, Blocks.IRON_BLOCK.defaultBlockState());
        set(level, state, cx - 13, 87, cz - 13, Blocks.SEA_LANTERN.defaultBlockState());

        int dxC = cx, dzC = cz - 15;
        for (int y = 71; y <= 94; y++) {
            int r = (y < 78) ? 3 : (y < 88 ? 2 : 1);
            for (int[] c : new int[][]{{-r, -r}, {r, -r}, {-r, r}, {r, r}}) {
                set(level, state, dxC + c[0], y, dzC + c[1],
                        (y % 4 == 0 ? Blocks.CUT_RED_SANDSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
            }
            if (y % 5 == 0) {
                for (int i = -r; i <= r; i++) {
                    set(level, state, dxC + i, y, dzC - r, Blocks.DARK_PRISMARINE.defaultBlockState());
                    set(level, state, dxC + i, y, dzC + r, Blocks.DARK_PRISMARINE.defaultBlockState());
                    set(level, state, dxC - r, y, dzC + i, Blocks.DARK_PRISMARINE.defaultBlockState());
                    set(level, state, dxC + r, y, dzC + i, Blocks.DARK_PRISMARINE.defaultBlockState());
                }
            }
            if (y % 2 == 0) {
                set(level, state, dxC, y, dzC, Blocks.SEA_LANTERN.defaultBlockState());
            } else {
                set(level, state, dxC, y, dzC, Blocks.PRISMARINE_BRICKS.defaultBlockState());
            }
        }
        for (int y = 50; y <= 70; y++) {
            set(level, state, dxC, y, dzC, (y % 3 == 0 ? Blocks.SEA_LANTERN : Blocks.IRON_BARS).defaultBlockState());
        }
        set(level, state, dxC, 95, dzC, Blocks.SEA_LANTERN.defaultBlockState());
        set(level, state, dxC, 96, dzC, Blocks.END_ROD.defaultBlockState());

        fill(level, state, cx + 14, 71, cz - 2, cx + 15, 84, cz - 1, Blocks.YELLOW_CONCRETE.defaultBlockState());
        set(level, state, cx + 16, 82, cz - 2, Blocks.YELLOW_CONCRETE.defaultBlockState());
        set(level, state, cx + 17, 83, cz - 2, Blocks.YELLOW_CONCRETE.defaultBlockState());
        for (int armX = 14; armX <= 26; armX++) {
            set(level, state, cx + armX, 84, cz - 2, Blocks.YELLOW_CONCRETE.defaultBlockState());
            set(level, state, cx + armX, 85, cz - 2, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int cy = 75; cy <= 83; cy++) {
            set(level, state, cx + 25, cy, cz - 2, Blocks.CHAIN.defaultBlockState());
        }
        set(level, state, cx + 25, 74, cz - 2, Blocks.IRON_BLOCK.defaultBlockState());
        fill(level, state, cx + 24, 71, cz - 3, cx + 26, 73, cz - 1, Blocks.PRISMARINE_BRICKS.defaultBlockState());

        fill(level, state, cx - 2, 71, cz - 8, cx + 2, 71, cz - 7, Blocks.PRISMARINE_BRICKS.defaultBlockState());
        placeChest(level, state, cx, 72, cz - 8, Direction.SOUTH, 3, true, random);
        placeBarrel(level, state, cx - 2, 72, cz - 8, Direction.UP, 3, random);
        placeBarrel(level, state, cx + 2, 72, cz - 8, Direction.UP, 3, random);

        DeepGuardianBossEntity boss = new DeepGuardianBossEntity(ModEntities.DEEP_GUARDIAN_BOSS, level);
        boss.setPos(cx + 0.5, 71.5, cz + 3.5);
        level.addFreshEntity(boss);

        return new MutableBoundingBox(cx - 27, 50, cz - 27, cx + 28, 98, cz + 27);
    }
}
