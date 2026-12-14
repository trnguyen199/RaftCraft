package com.raftcraft.world;

import com.raftcraft.entity.DeepGuardianBossEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * Generates large, detailed, multi-level ocean structures (islands, shipwrecks, lighthouses, sea rigs),
 * handles safe clearing back to ocean water, and populates tiered loot chests.
 */
public final class StructureBuilder {
    private StructureBuilder() {}

    public static void clearBoxToOcean(ServerLevel level, BoundingBox box, RaftWorldState state) {
        if (box == null) return;

        level.getEntitiesOfClass(DeepGuardianBossEntity.class,
                new AABB(
                        box.minX() - 4, box.minY() - 4, box.minZ() - 4,
                        box.maxX() + 5, box.maxY() + 12, box.maxZ() + 5),
                e -> true).forEach(Entity::discard);

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        int clearFlags = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    mutable.set(x, y, z);
                    BlockState existing = level.getBlockState(mutable);
                    if (y <= RaftWorldState.RAFT_WATER_Y) {
                        if (!existing.is(Blocks.WATER) && !state.isProtectedSafeZone(mutable)) {
                            level.setBlock(mutable, Blocks.WATER.defaultBlockState(), clearFlags);
                        }
                    } else {
                        if (!existing.isAir() && !state.isProtectedSafeZone(mutable)) {
                            level.setBlock(mutable, Blocks.AIR.defaultBlockState(), clearFlags);
                        }
                    }
                }
            }
        }
    }

    public static String spawnTieredIsland(ServerLevel level, RaftWorldState state, BlockPos center, int tier) {
        RandomSource random = level.getRandom();
        String structureName;
        if (tier <= 1) {
            structureName = random.nextBoolean() ? "sand_island" : "coconut_islet";
        } else if (tier == 2) {
            structureName = random.nextBoolean() ? "pirate_shipwreck" : "lighthouse";
        } else {
            structureName = "sea_rig_boss";
        }
        return spawnNamedStructure(level, state, center, tier, structureName);
    }

    public static String spawnNamedStructure(ServerLevel level, RaftWorldState state, BlockPos center,
                                             int tier, String structureName) {
        RandomSource random = level.getRandom();
        BoundingBox box = switch (structureName) {
            case "sand_island" -> IslandStructureBuilders.buildSandIsland(level, state, center, random);
            case "coconut_islet" -> IslandStructureBuilders.buildCoconutIslet(level, state, center, random);
            case "pirate_shipwreck" -> ShipAndRigBuilders.buildPirateShipwreck(level, state, center, random);
            case "lighthouse" -> IslandStructureBuilders.buildLighthouseHarbor(level, state, center, random);
            default -> ShipAndRigBuilders.buildSeaRigBoss(level, state, center, random);
        };
        state.setLastIsland(box, center, tier);
        return structureName;
    }

    public static void fillTierChest(ChestBlockEntity chest, int tier, RandomSource random) {
        chest.setItem(0, new ItemStack(ModItems.RAFT_PLANK, 5 + random.nextInt(6)));
        chest.setItem(1, new ItemStack(ModItems.IRON_NAIL, 3 + random.nextInt(4)));
        if (tier == 1) {
            chest.setItem(2, new ItemStack(ModItems.COCONUT, 2 + random.nextInt(3)));
            chest.setItem(3, new ItemStack(ModItems.FRESH_WATER_BOTTLE, 1 + random.nextInt(2)));
            chest.setItem(4, new ItemStack(Items.MELON_SEEDS, 2 + random.nextInt(2)));
            chest.setItem(5, new ItemStack(ModItems.VINE_ROPE, 2 + random.nextInt(3)));
            if (random.nextFloat() < 0.60f) {
                chest.setItem(6, new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1));
            }
        } else if (tier == 2) {
            chest.setItem(2, new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 1 + random.nextInt(2)));
            chest.setItem(3, new ItemStack(Items.IRON_INGOT, 4 + random.nextInt(5)));
            chest.setItem(4, new ItemStack(ModItems.FRESH_WATER_BOTTLE, 2 + random.nextInt(2)));
            chest.setItem(5, new ItemStack(Items.COOKED_SALMON, 3 + random.nextInt(3)));
            chest.setItem(6, new ItemStack(ModItems.PLASTIC_SCRAP, 4 + random.nextInt(4)));
            chest.setItem(7, new ItemStack(Items.SPYGLASS, 1));
        } else {
            chest.setItem(2, new ItemStack(ModItems.BLUEPRINT_FRAGMENT, 2 + random.nextInt(3)));
            chest.setItem(3, new ItemStack(Items.DIAMOND, 1 + random.nextInt(3)));
            chest.setItem(4, new ItemStack(Items.IRON_INGOT, 6 + random.nextInt(5)));
            chest.setItem(5, new ItemStack(ModItems.IRON_SPEAR, 1));
            chest.setItem(6, new ItemStack(ModItems.COOKED_SHARK_MEAT, 4 + random.nextInt(3)));
            chest.setItem(7, new ItemStack(Items.GOLDEN_APPLE, 1));
        }
        chest.setChanged();
    }
}
