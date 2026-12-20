package com.raftcraft.block.entity;

import com.raftcraft.block.GrillBlock;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.screen.GrillScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Raft Grill BlockEntity for cooking fish, shark meat, potatoes, and kelp.
 */
public class GrillBlockEntity extends BlockEntity implements ImplementedInventory, MenuProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int COOK_TOTAL = 100;

    private static final Map<Item, Item> COOKING_MAP = Map.ofEntries(
            Map.entry(Items.COD, Items.COOKED_COD),
            Map.entry(Items.SALMON, Items.COOKED_SALMON),
            Map.entry(Items.TROPICAL_FISH, Items.COOKED_COD),
            Map.entry(ModItems.RAW_SHARK_MEAT, ModItems.COOKED_SHARK_MEAT),
            Map.entry(Items.POTATO, Items.BAKED_POTATO),
            Map.entry(Items.KELP, Items.DRIED_KELP),
            Map.entry(Items.BEEF, Items.COOKED_BEEF),
            Map.entry(Items.PORKCHOP, Items.COOKED_PORKCHOP),
            Map.entry(Items.CHICKEN, Items.COOKED_CHICKEN),
            Map.entry(Items.MUTTON, Items.COOKED_MUTTON),
            Map.entry(Items.RABBIT, Items.COOKED_RABBIT)
    );

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int burnTime = 0;
    private int burnDuration = 0;
    private int cookProgress = 0;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTime;
                case 1 -> burnDuration;
                case 2 -> cookProgress;
                case 3 -> COOK_TOTAL;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> burnTime = value;
                case 1 -> burnDuration = value;
                case 2 -> cookProgress = value;
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public GrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRILL, pos, state);
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.raftcraft.grill");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new GrillScreenHandler(syncId, playerInventory, this, containerData);
    }

    public static boolean isCookable(ItemStack stack) {
        return !stack.isEmpty() && COOKING_MAP.containsKey(stack.getItem());
    }

    private boolean canCook() {
        ItemStack input = items.get(SLOT_INPUT);
        Item resultItem = COOKING_MAP.get(input.getItem());
        if (resultItem == null) return false;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        return output.is(resultItem) && output.getCount() < output.getMaxStackSize();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GrillBlockEntity be) {
        boolean wasLit = be.burnTime > 0;
        boolean dirty = false;

        if (be.burnTime > 0) {
            be.burnTime--;
        }

        if (be.canCook()) {
            if (be.burnTime <= 0) {
                ItemStack fuel = be.items.get(SLOT_FUEL);
                int fuelTicks = WaterPurifierBlockEntity.getFuelTicks(fuel);
                if (fuelTicks > 0) {
                    be.burnTime = fuelTicks;
                    be.burnDuration = fuelTicks;
                    fuel.shrink(1);
                    dirty = true;
                }
            }

            if (be.burnTime > 0) {
                be.cookProgress++;
                if (be.cookProgress >= COOK_TOTAL) {
                    be.cookProgress = 0;
                    Item resultItem = COOKING_MAP.get(be.items.get(SLOT_INPUT).getItem());
                    be.items.get(SLOT_INPUT).shrink(1);
                    ItemStack out = be.items.get(SLOT_OUTPUT);
                    if (out.isEmpty()) {
                        be.items.set(SLOT_OUTPUT, new ItemStack(resultItem));
                    } else {
                        out.grow(1);
                    }
                    dirty = true;
                }
            } else if (be.cookProgress > 0) {
                be.cookProgress = Math.max(0, be.cookProgress - 2);
            }
        } else {
            be.cookProgress = 0;
        }

        boolean isLit = be.burnTime > 0;
        if (wasLit != isLit) {
            level.setBlock(pos, state.setValue(GrillBlock.LIT, isLit), Block.UPDATE_ALL);
            dirty = true;
        }
        if (dirty) {
            be.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putInt("CookProgress", cookProgress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, items, registries);
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        cookProgress = tag.getInt("CookProgress");
    }
}
