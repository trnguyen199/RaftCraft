package com.raftcraft.block.entity;

import com.raftcraft.block.WaterPurifierBlock;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.screen.WaterPurifierScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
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

/**
 * Distills Sea Water Bottles (slot 0) into Fresh Water Bottles (slot 2) using wooden fuel (slot 1).
 */
public class WaterPurifierBlockEntity extends BlockEntity implements ImplementedInventory, MenuProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int COOK_TOTAL = 160;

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

    public WaterPurifierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATER_PURIFIER, pos, state);
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.raftcraft.water_purifier");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new WaterPurifierScreenHandler(syncId, playerInventory, this, containerData);
    }

    public static int getFuelTicks(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        Item item = stack.getItem();
        if (item == ModItems.RAFT_PLANK) return 300;
        if (item == ModItems.PALM_LEAF) return 150;
        if (item == ModItems.PLASTIC_SCRAP) return 200;
        if (item == Items.STICK) return 100;
        if (item == Items.COAL || item == Items.CHARCOAL) return 1600;
        if (stack.is(ItemTags.PLANKS)) return 300;
        if (stack.is(ItemTags.LOGS)) return 400;
        return 0;
    }

    private boolean canPurify() {
        ItemStack input = items.get(SLOT_INPUT);
        if (!input.is(ModItems.SEA_WATER_BOTTLE)) return false;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        return output.is(ModItems.FRESH_WATER_BOTTLE) && output.getCount() < output.getMaxStackSize();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, WaterPurifierBlockEntity be) {
        boolean wasLit = be.burnTime > 0;
        boolean dirty = false;

        if (be.burnTime > 0) {
            be.burnTime--;
        }

        if (be.canPurify()) {
            if (be.burnTime <= 0) {
                ItemStack fuel = be.items.get(SLOT_FUEL);
                int fuelTicks = getFuelTicks(fuel);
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
                    be.items.get(SLOT_INPUT).shrink(1);
                    ItemStack out = be.items.get(SLOT_OUTPUT);
                    if (out.isEmpty()) {
                        be.items.set(SLOT_OUTPUT, new ItemStack(ModItems.FRESH_WATER_BOTTLE));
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
            level.setBlock(pos, state.setValue(WaterPurifierBlock.LIT, isLit), Block.UPDATE_ALL);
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
        burnTime = tag.getIntOr("BurnTime", 0);
        burnDuration = tag.getIntOr("BurnDuration", 0);
        cookProgress = tag.getIntOr("CookProgress", 0);
    }
}
