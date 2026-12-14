package com.raftcraft.screen;

import com.raftcraft.block.entity.WaterPurifierBlockEntity;
import com.raftcraft.registry.ModItems;
import com.raftcraft.registry.ModScreenHandlers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIntArray;
import net.minecraft.util.IntArray;

public class WaterPurifierScreenHandler extends Container {
    private final IInventory container;
    private final IIntArray data;

    public WaterPurifierScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new Inventory(3), new IntArray(4));
    }

    public WaterPurifierScreenHandler(int syncId, PlayerInventory playerInventory, IInventory container, IIntArray data) {
        super(ModScreenHandlers.WATER_PURIFIER, syncId);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;
        container.startOpen(playerInventory.player);
        this.addDataSlots(data);

        this.addSlot(new Slot(container, WaterPurifierBlockEntity.SLOT_INPUT, 56, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() == ModItems.SEA_WATER_BOTTLE;
            }
        });
        this.addSlot(new Slot(container, WaterPurifierBlockEntity.SLOT_FUEL, 56, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return WaterPurifierBlockEntity.getFuelTicks(stack) > 0;
            }
        });
        this.addSlot(new Slot(container, WaterPurifierBlockEntity.SLOT_OUTPUT, 116, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    public boolean isBurning() {
        return data.get(0) > 0;
    }

    public int getBurnProgress(int height) {
        int burnDuration = data.get(1);
        if (burnDuration == 0) burnDuration = 200;
        return data.get(0) * height / burnDuration;
    }

    public int getCookProgress(int width) {
        int total = data.get(3);
        if (total == 0) total = WaterPurifierBlockEntity.COOK_TOTAL;
        return data.get(2) * width / total;
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            newStack = original.copy();
            if (invSlot < 3) {
                if (!this.moveItemStackTo(original, 3, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (original.getItem() == ModItems.SEA_WATER_BOTTLE) {
                    if (!this.moveItemStackTo(original, 0, 1, false)) return ItemStack.EMPTY;
                } else if (WaterPurifierBlockEntity.getFuelTicks(original) > 0) {
                    if (!this.moveItemStackTo(original, 1, 2, false)) return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (original.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return newStack;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return container.stillValid(player);
    }
}
