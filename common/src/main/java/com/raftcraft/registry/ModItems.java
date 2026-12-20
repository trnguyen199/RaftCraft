package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.item.*;
import com.raftcraft.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.function.BiConsumer;

public final class ModItems {
    public static Item SCRAP_HOOK;
    public static Item WOODEN_SPEAR;
    public static Item IRON_SPEAR;
    public static Item SHARK_TOOTH_SPEAR;
    public static Item SURVIVAL_GUIDE;
    public static Item SIGNAL_COMPASS;
    public static Item SEA_WATER_BOTTLE;
    public static Item FRESH_WATER_BOTTLE;
    public static Item COCONUT;
    public static Item RAW_SHARK_MEAT;
    public static Item COOKED_SHARK_MEAT;
    public static Item PLASTIC_SCRAP;
    public static Item PALM_LEAF;
    public static Item IRON_NAIL;
    public static Item VINE_ROPE;
    public static Item BLUEPRINT_FRAGMENT;
    public static Item SHARK_TOOTH;
    public static Item ABYSSAL_CORE;

    public static Item RAFT_PLANK;
    public static Item REINFORCED_RAFT_PLANK;
    public static Item COLLECTION_NET;
    public static Item WATER_PURIFIER;
    public static Item GRILL;
    public static Item PLANTER_BOX;
    public static Item ANCHOR;
    public static Item SAIL;
    public static Item PALM_LOG;
    public static Item PALM_LEAVES;
    public static Item PALM_SAPLING;

    public static Item SHARK_SPAWN_EGG;
    public static Item DEEP_GUARDIAN_SPAWN_EGG;

    public static CreativeModeTab RAFTCRAFT_TAB;

    private ModItems() {}

    public static void register(BiConsumer<ResourceLocation, Item> registrar) {
        SCRAP_HOOK = reg(registrar, "scrap_hook", new ScrapHookItem(new Item.Properties().durability(256)));
        WOODEN_SPEAR = reg(registrar, "wooden_spear", new SpearItem(5.0f, -2.5f, 1.5, 3.0f, new Item.Properties().durability(96)));
        IRON_SPEAR = reg(registrar, "iron_spear", new SpearItem(7.5f, -2.3f, 2.0, 5.5f, new Item.Properties().durability(280)));
        SHARK_TOOTH_SPEAR = reg(registrar, "shark_tooth_spear", new SpearItem(9.0f, -2.2f, 2.2, 7.0f, new Item.Properties().durability(420)));

        SURVIVAL_GUIDE = reg(registrar, "survival_guide", new SurvivalGuideItem(new Item.Properties().stacksTo(1)));
        SIGNAL_COMPASS = reg(registrar, "signal_compass", new SignalCompassItem(new Item.Properties().stacksTo(1)));

        SEA_WATER_BOTTLE = reg(registrar, "sea_water_bottle", new DrinkableBottleItem(false, 1, new Item.Properties().stacksTo(16)));
        FRESH_WATER_BOTTLE = reg(registrar, "fresh_water_bottle", new DrinkableBottleItem(true, 8, new Item.Properties().stacksTo(16)));

        COCONUT = reg(registrar, "coconut", new CoconutItem(new Item.Properties().food(
                new FoodProperties.Builder().nutrition(3).saturationModifier(0.4f).alwaysEdible().build())));
        RAW_SHARK_MEAT = reg(registrar, "raw_shark_meat", new Item(new Item.Properties().food(
                new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).build())));
        COOKED_SHARK_MEAT = reg(registrar, "cooked_shark_meat", new Item(new Item.Properties().food(
                new FoodProperties.Builder().nutrition(8).saturationModifier(0.8f).build())));

        PLASTIC_SCRAP = reg(registrar, "plastic_scrap", new Item(new Item.Properties()));
        PALM_LEAF = reg(registrar, "palm_leaf", new Item(new Item.Properties()));
        IRON_NAIL = reg(registrar, "iron_nail", new Item(new Item.Properties()));
        VINE_ROPE = reg(registrar, "vine_rope", new Item(new Item.Properties()));
        BLUEPRINT_FRAGMENT = reg(registrar, "blueprint_fragment", new Item(new Item.Properties()));
        SHARK_TOOTH = reg(registrar, "shark_tooth", new Item(new Item.Properties()));
        ABYSSAL_CORE = reg(registrar, "abyssal_core", new Item(new Item.Properties().stacksTo(16)));

        RAFT_PLANK = regBlock(registrar, "raft_plank", ModBlocks.RAFT_PLANK);
        REINFORCED_RAFT_PLANK = regBlock(registrar, "reinforced_raft_plank", ModBlocks.REINFORCED_RAFT_PLANK);
        COLLECTION_NET = regBlock(registrar, "collection_net", ModBlocks.COLLECTION_NET);
        WATER_PURIFIER = regBlock(registrar, "water_purifier", ModBlocks.WATER_PURIFIER);
        GRILL = regBlock(registrar, "grill", ModBlocks.GRILL);
        PLANTER_BOX = regBlock(registrar, "planter_box", ModBlocks.PLANTER_BOX);
        ANCHOR = regBlock(registrar, "anchor", ModBlocks.ANCHOR);
        SAIL = regBlock(registrar, "sail", ModBlocks.SAIL);
        PALM_LOG = regBlock(registrar, "palm_log", ModBlocks.PALM_LOG);
        PALM_LEAVES = regBlock(registrar, "palm_leaves", ModBlocks.PALM_LEAVES);
        PALM_SAPLING = regBlock(registrar, "palm_sapling", ModBlocks.PALM_SAPLING);

        SHARK_SPAWN_EGG = reg(registrar, "shark_spawn_egg",
                Services.PLATFORM.createSpawnEgg(() -> ModEntities.SHARK, 0x4C6B7C, 0xD0DCE2, new Item.Properties()));
        DEEP_GUARDIAN_SPAWN_EGG = reg(registrar, "deep_guardian_spawn_egg",
                Services.PLATFORM.createSpawnEgg(() -> ModEntities.DEEP_GUARDIAN_BOSS, 0x1D5C63, 0x5EEAD4, new Item.Properties()));
    }

    public static void registerCreativeTab(BiConsumer<ResourceLocation, CreativeModeTab> registrar) {
        RAFTCRAFT_TAB = Services.PLATFORM.createCreativeTab(
                Component.translatable("itemGroup.raftcraft.raftcraft_tab"),
                () -> new ItemStack(SCRAP_HOOK),
                (params, output) -> {
                    output.accept(SURVIVAL_GUIDE);
                    output.accept(SCRAP_HOOK);
                    output.accept(WOODEN_SPEAR);
                    output.accept(IRON_SPEAR);
                    output.accept(SIGNAL_COMPASS);
                    output.accept(RAFT_PLANK);
                    output.accept(REINFORCED_RAFT_PLANK);
                    output.accept(COLLECTION_NET);
                    output.accept(WATER_PURIFIER);
                    output.accept(GRILL);
                    output.accept(PLANTER_BOX);
                    output.accept(ANCHOR);
                    output.accept(SAIL);
                    output.accept(SEA_WATER_BOTTLE);
                    output.accept(FRESH_WATER_BOTTLE);
                    output.accept(COCONUT);
                    output.accept(RAW_SHARK_MEAT);
                    output.accept(COOKED_SHARK_MEAT);
                    output.accept(PLASTIC_SCRAP);
                    output.accept(PALM_LEAF);
                    output.accept(IRON_NAIL);
                    output.accept(VINE_ROPE);
                    output.accept(BLUEPRINT_FRAGMENT);
                    output.accept(SHARK_TOOTH);
                    output.accept(PALM_LOG);
                    output.accept(PALM_LEAVES);
                    output.accept(PALM_SAPLING);
                    output.accept(SHARK_SPAWN_EGG);
                    output.accept(DEEP_GUARDIAN_SPAWN_EGG);
                }
        );
        registrar.accept(Constants.id("raftcraft_tab"), RAFTCRAFT_TAB);
    }

    private static Item reg(BiConsumer<ResourceLocation, Item> registrar, String name, Item item) {
        registrar.accept(Constants.id(name), item);
        return item;
    }

    private static Item regBlock(BiConsumer<ResourceLocation, Item> registrar, String name, Block block) {
        return reg(registrar, name, new BlockItem(block, new Item.Properties()));
    }
}
