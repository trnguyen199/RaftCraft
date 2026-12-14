package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.item.*;
import com.raftcraft.platform.Services;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Food;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.function.BiConsumer;

public final class ModItems {
    public static Item SCRAP_HOOK;
    public static Item WOODEN_SPEAR;
    public static Item IRON_SPEAR;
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

    public static final ItemGroup RAFTCRAFT_TAB = new ItemGroup("raftcraft.raftcraft_tab") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(SCRAP_HOOK);
        }
    };

    private ModItems() {}

    private static Item.Properties props() {
        return new Item.Properties().tab(RAFTCRAFT_TAB);
    }

    public static void register(BiConsumer<ResourceLocation, Item> registrar) {
        SCRAP_HOOK = reg(registrar, "scrap_hook", new ScrapHookItem(props().durability(256)));
        WOODEN_SPEAR = reg(registrar, "wooden_spear", new SpearItem(5.0f, -2.5f, 1.5, 3.0f, props().durability(96)));
        IRON_SPEAR = reg(registrar, "iron_spear", new SpearItem(7.5f, -2.3f, 2.0, 5.5f, props().durability(280)));

        SURVIVAL_GUIDE = reg(registrar, "survival_guide", new SurvivalGuideItem(props().stacksTo(1)));
        SIGNAL_COMPASS = reg(registrar, "signal_compass", new SignalCompassItem(props().stacksTo(1)));

        SEA_WATER_BOTTLE = reg(registrar, "sea_water_bottle", new DrinkableBottleItem(false, 1, props().stacksTo(16)));
        FRESH_WATER_BOTTLE = reg(registrar, "fresh_water_bottle", new DrinkableBottleItem(true, 8, props().stacksTo(16)));

        COCONUT = reg(registrar, "coconut", new CoconutItem(props().food(
                new Food.Builder().nutrition(3).saturationMod(0.4f).alwaysEat().build())));
        RAW_SHARK_MEAT = reg(registrar, "raw_shark_meat", new Item(props().food(
                new Food.Builder().nutrition(3).saturationMod(0.3f).build())));
        COOKED_SHARK_MEAT = reg(registrar, "cooked_shark_meat", new Item(props().food(
                new Food.Builder().nutrition(8).saturationMod(0.8f).build())));

        PLASTIC_SCRAP = reg(registrar, "plastic_scrap", new Item(props()));
        PALM_LEAF = reg(registrar, "palm_leaf", new Item(props()));
        IRON_NAIL = reg(registrar, "iron_nail", new Item(props()));
        VINE_ROPE = reg(registrar, "vine_rope", new Item(props()));
        BLUEPRINT_FRAGMENT = reg(registrar, "blueprint_fragment", new Item(props()));
        SHARK_TOOTH = reg(registrar, "shark_tooth", new Item(props()));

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
                Services.PLATFORM.createSpawnEgg(() -> ModEntities.SHARK, 0x4C6B7C, 0xD0DCE2, props()));
        DEEP_GUARDIAN_SPAWN_EGG = reg(registrar, "deep_guardian_spawn_egg",
                Services.PLATFORM.createSpawnEgg(() -> ModEntities.DEEP_GUARDIAN_BOSS, 0x1D5C63, 0x5EEAD4, props()));
    }

    private static Item reg(BiConsumer<ResourceLocation, Item> registrar, String name, Item item) {
        item.setRegistryName(Constants.id(name));
        registrar.accept(Constants.id(name), item);
        return item;
    }

    private static Item regBlock(BiConsumer<ResourceLocation, Item> registrar, String name, Block block) {
        return reg(registrar, name, new BlockItem(block, props()));
    }
}
