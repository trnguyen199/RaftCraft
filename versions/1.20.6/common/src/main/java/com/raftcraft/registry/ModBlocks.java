package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.block.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.function.BiConsumer;

public final class ModBlocks {
    public static Block RAFT_PLANK;
    public static Block REINFORCED_RAFT_PLANK;
    public static Block COLLECTION_NET;
    public static Block WATER_PURIFIER;
    public static Block GRILL;
    public static Block PLANTER_BOX;
    public static Block ANCHOR;
    public static Block SAIL;
    public static Block PALM_LOG;
    public static Block PALM_LEAVES;
    public static Block PALM_SAPLING;

    private ModBlocks() {}

    public static void register(BiConsumer<ResourceLocation, Block> registrar) {
        RAFT_PLANK = reg(registrar, "raft_plank", new RaftPlankBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.6f, 3.0f).sound(SoundType.WOOD)));
        REINFORCED_RAFT_PLANK = reg(registrar, "reinforced_raft_plank", new ReinforcedRaftBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.8f, 7.0f).sound(SoundType.METAL)));
        COLLECTION_NET = reg(registrar, "collection_net", new CollectionNetBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.0f, 2.0f).noOcclusion().sound(SoundType.WOOL)));
        WATER_PURIFIER = reg(registrar, "water_purifier", new WaterPurifierBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 4.0f).noOcclusion()
                        .lightLevel(state -> state.getValue(WaterPurifierBlock.LIT) ? 10 : 0).sound(SoundType.METAL)));
        GRILL = reg(registrar, "grill", new GrillBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f, 4.0f).noOcclusion()
                        .lightLevel(state -> state.getValue(GrillBlock.LIT) ? 12 : 0).sound(SoundType.STONE)));
        PLANTER_BOX = reg(registrar, "planter_box", new PlanterBoxBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(1.5f, 2.5f).noOcclusion().sound(SoundType.WOOD)));
        ANCHOR = reg(registrar, "anchor", new AnchorBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 6.0f).noOcclusion().sound(SoundType.ANVIL)));
        SAIL = reg(registrar, "sail", new SailBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.2f, 2.0f).noOcclusion().sound(SoundType.WOOL)));
        PALM_LOG = reg(registrar, "palm_log", new RotatedPillarBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0f).sound(SoundType.WOOD)));
        PALM_LEAVES = reg(registrar, "palm_leaves", new LeavesBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2f).randomTicks().noOcclusion().sound(SoundType.GRASS)));
        PALM_SAPLING = reg(registrar, "palm_sapling", new PalmSaplingBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)));
    }

    private static Block reg(BiConsumer<ResourceLocation, Block> registrar, String name, Block block) {
        registrar.accept(Constants.id(name), block);
        return block;
    }
}
