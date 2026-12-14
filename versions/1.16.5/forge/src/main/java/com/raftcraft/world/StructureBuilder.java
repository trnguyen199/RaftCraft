package com.raftcraft.world;

import com.raftcraft.entity.DeepGuardianBossEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Generates large, detailed, multi-level ocean structures (islands, shipwrecks, lighthouses, sea rigs),
 * handles safe clearing back to ocean water, and populates tiered loot chests.
 */
public final class StructureBuilder {
    private StructureBuilder() {}

    public static void clearBoxToOcean(ServerWorld level, MutableBoundingBox box, RaftWorldState state) {
        if (box == null) return;

        level.getEntitiesOfClass(DeepGuardianBossEntity.class,
                new AxisAlignedBB(
                        box.x0 - 4, box.y0 - 4, box.z0 - 4,
                        box.x1 + 5, box.y1 + 12, box.z1 + 5),
                e -> true).forEach(Entity::remove);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        int clearFlags = 18;
        for (int x = box.x0; x <= box.x1; x++) {
            for (int z = box.z0; z <= box.z1; z++) {
                for (int y = box.y0; y <= box.y1; y++) {
                    mutable.set(x, y, z);
                    BlockState existing = level.getBlockState(mutable);
                    if (y <= RaftWorldState.RAFT_WATER_Y) {
                        if (!existing.is(Blocks.WATER) && !state.isProtectedSafeZone(mutable)) {
                            level.setBlock(mutable, Blocks.WATER.defaultBlockState(), clearFlags);
                        }
                    } else {
                        if (!level.isEmptyBlock(mutable) && !state.isProtectedSafeZone(mutable)) {
                            level.setBlock(mutable, Blocks.AIR.defaultBlockState(), clearFlags);
                        }
                    }
                }
            }
        }
    }

    public static String spawnTieredIsland(ServerWorld level, RaftWorldState state, BlockPos center, int tier) {
        Random random = level.random;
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

    public static String spawnNamedStructure(ServerWorld level, RaftWorldState state, BlockPos center,
                                             int tier, String structureName) {
        Random random = level.random;
        MutableBoundingBox box;
        switch (structureName) {
            case "sand_island":
                box = IslandStructureBuilders.buildSandIsland(level, state, center, random);
                break;
            case "coconut_islet":
                box = IslandStructureBuilders.buildCoconutIslet(level, state, center, random);
                break;
            case "pirate_shipwreck":
                box = ShipAndRigBuilders.buildPirateShipwreck(level, state, center, random);
                break;
            case "lighthouse":
                box = IslandStructureBuilders.buildLighthouseHarbor(level, state, center, random);
                break;
            default:
                box = ShipAndRigBuilders.buildSeaRigBoss(level, state, center, random);
                break;
        }
        state.setLastIsland(box, center, tier);
        return structureName;
    }

    public static void fillTierChest(ChestTileEntity chest, int tier, Random random) {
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
            chest.setItem(7, new ItemStack(Items.COMPASS, 1));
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
