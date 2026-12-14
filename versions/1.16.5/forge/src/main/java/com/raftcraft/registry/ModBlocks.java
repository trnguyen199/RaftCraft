package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.block.*;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.RotatedPillarBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ToolType;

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
                AbstractBlock.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(1.6f, 3.0f).sound(SoundType.WOOD).harvestTool(ToolType.AXE)));
        REINFORCED_RAFT_PLANK = reg(registrar, "reinforced_raft_plank", new ReinforcedRaftBlock(
                AbstractBlock.Properties.of(Material.METAL, MaterialColor.METAL).strength(3.8f, 7.0f).sound(SoundType.METAL).harvestTool(ToolType.PICKAXE)));
        COLLECTION_NET = reg(registrar, "collection_net", new CollectionNetBlock(
                AbstractBlock.Properties.of(Material.WOOL, MaterialColor.COLOR_BROWN).strength(1.0f, 2.0f).noOcclusion().sound(SoundType.WOOL).harvestTool(ToolType.AXE)));
        WATER_PURIFIER = reg(registrar, "water_purifier", new WaterPurifierBlock(
                AbstractBlock.Properties.of(Material.METAL, MaterialColor.METAL).strength(2.5f, 4.0f).noOcclusion()
                        .lightLevel(state -> state.getValue(WaterPurifierBlock.LIT) ? 10 : 0).sound(SoundType.METAL).harvestTool(ToolType.PICKAXE)));
        GRILL = reg(registrar, "grill", new GrillBlock(
                AbstractBlock.Properties.of(Material.STONE, MaterialColor.STONE).strength(2.0f, 4.0f).noOcclusion()
                        .lightLevel(state -> state.getValue(GrillBlock.LIT) ? 12 : 0).sound(SoundType.STONE).harvestTool(ToolType.PICKAXE)));
        PLANTER_BOX = reg(registrar, "planter_box", new PlanterBoxBlock(
                AbstractBlock.Properties.of(Material.WOOD, MaterialColor.DIRT).strength(1.5f, 2.5f).noOcclusion().sound(SoundType.WOOD).harvestTool(ToolType.AXE)));
        ANCHOR = reg(registrar, "anchor", new AnchorBlock(
                AbstractBlock.Properties.of(Material.METAL, MaterialColor.METAL).strength(3.0f, 6.0f).noOcclusion().sound(SoundType.ANVIL).harvestTool(ToolType.PICKAXE)));
        SAIL = reg(registrar, "sail", new SailBlock(
                AbstractBlock.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.2f, 2.0f).noOcclusion().sound(SoundType.WOOL).harvestTool(ToolType.AXE)));
        PALM_LOG = reg(registrar, "palm_log", new RotatedPillarBlock(
                AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_BROWN).strength(2.0f).sound(SoundType.WOOD).harvestTool(ToolType.AXE)));
        PALM_LEAVES = reg(registrar, "palm_leaves", new LeavesBlock(
                AbstractBlock.Properties.of(Material.LEAVES, MaterialColor.PLANT).strength(0.2f).randomTicks().noOcclusion().sound(SoundType.GRASS)));
        PALM_SAPLING = reg(registrar, "palm_sapling", new PalmSaplingBlock(
                AbstractBlock.Properties.of(Material.PLANT, MaterialColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)));
    }

    private static Block reg(BiConsumer<ResourceLocation, Block> registrar, String name, Block block) {
        block.setRegistryName(Constants.id(name));
        registrar.accept(Constants.id(name), block);
        return block;
    }
}
