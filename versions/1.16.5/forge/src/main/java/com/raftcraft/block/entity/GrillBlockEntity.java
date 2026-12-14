package com.raftcraft.block.entity;

import com.raftcraft.block.GrillBlock;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.screen.GrillScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIntArray;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Raft Grill TileEntity for cooking fish, shark meat, potatoes, and kelp.
 */
public class GrillBlockEntity extends TileEntity implements ImplementedInventory, INamedContainerProvider, ITickableTileEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int COOK_TOTAL = 100;

    private static Map<Item, Item> cookingMap;

    private static Map<Item, Item> getCookingMap() {
        if (cookingMap == null) {
            Map<Item, Item> map = new HashMap<>();
            map.put(Items.COD, Items.COOKED_COD);
            map.put(Items.SALMON, Items.COOKED_SALMON);
            map.put(ModItems.RAW_SHARK_MEAT, ModItems.COOKED_SHARK_MEAT);
            map.put(Items.POTATO, Items.BAKED_POTATO);
            map.put(Items.KELP, Items.DRIED_KELP);
            map.put(Items.BEEF, Items.COOKED_BEEF);
            map.put(Items.PORKCHOP, Items.COOKED_PORKCHOP);
            map.put(Items.CHICKEN, Items.COOKED_CHICKEN);
            map.put(Items.MUTTON, Items.COOKED_MUTTON);
            map.put(Items.RABBIT, Items.COOKED_RABBIT);
            cookingMap = map;
        }
        return cookingMap;
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int burnTime = 0;
    private int burnDuration = 0;
    private int cookProgress = 0;

    private final IIntArray containerData = new IIntArray() {
        @Override
        public int get(int index) {
            switch (index) {
                case 0: return burnTime;
                case 1: return burnDuration;
                case 2: return cookProgress;
                case 3: return COOK_TOTAL;
                default: return 0;
            }
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0: burnTime = value; break;
                case 1: burnDuration = value; break;
                case 2: cookProgress = value; break;
                default: break;
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public GrillBlockEntity() {
        super(ModBlockEntities.GRILL);
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("block.raftcraft.grill");
    }

    @Override
    public @Nullable Container createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new GrillScreenHandler(syncId, playerInventory, this, containerData);
    }

    public static boolean isCookable(ItemStack stack) {
        return !stack.isEmpty() && getCookingMap().containsKey(stack.getItem());
    }

    private boolean canCook() {
        ItemStack input = items.get(SLOT_INPUT);
        Item resultItem = getCookingMap().get(input.getItem());
        if (resultItem == null) return false;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        return output.getItem() == resultItem && output.getCount() < output.getMaxStackSize();
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        boolean wasLit = this.burnTime > 0;
        boolean dirty = false;

        if (this.burnTime > 0) {
            this.burnTime--;
        }

        if (this.canCook()) {
            if (this.burnTime <= 0) {
                ItemStack fuel = this.items.get(SLOT_FUEL);
                int fuelTicks = WaterPurifierBlockEntity.getFuelTicks(fuel);
                if (fuelTicks > 0) {
                    this.burnTime = fuelTicks;
                    this.burnDuration = fuelTicks;
                    fuel.shrink(1);
                    dirty = true;
                }
            }

            if (this.burnTime > 0) {
                this.cookProgress++;
                if (this.cookProgress >= COOK_TOTAL) {
                    this.cookProgress = 0;
                    Item resultItem = getCookingMap().get(this.items.get(SLOT_INPUT).getItem());
                    this.items.get(SLOT_INPUT).shrink(1);
                    ItemStack out = this.items.get(SLOT_OUTPUT);
                    if (out.isEmpty()) {
                        this.items.set(SLOT_OUTPUT, new ItemStack(resultItem));
                    } else {
                        out.grow(1);
                    }
                    dirty = true;
                }
            } else if (this.cookProgress > 0) {
                this.cookProgress = Math.max(0, this.cookProgress - 2);
            }
        } else {
            this.cookProgress = 0;
        }

        boolean isLit = this.burnTime > 0;
        if (wasLit != isLit) {
            BlockState state = this.level.getBlockState(this.worldPosition);
            if (state.getBlock() instanceof GrillBlock) {
                this.level.setBlock(this.worldPosition, state.setValue(GrillBlock.LIT, isLit), 3);
            }
            dirty = true;
        }
        if (dirty) {
            this.setChanged();
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ItemStackHelper.saveAllItems(tag, items);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putInt("CookProgress", cookProgress);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        ItemStackHelper.loadAllItems(tag, items);
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        cookProgress = tag.getInt("CookProgress");
    }
}
