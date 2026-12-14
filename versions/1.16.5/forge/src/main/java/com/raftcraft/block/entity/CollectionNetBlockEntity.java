package com.raftcraft.block.entity;

import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.screen.CollectionNetScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;
import javax.annotation.Nullable;

import java.util.List;

/**
 * 18-slot Collection Net TileEntity that captures drifting debris and items on contact.
 */
public class CollectionNetBlockEntity extends TileEntity implements ImplementedInventory, INamedContainerProvider, ITickableTileEntity {
    private final NonNullList<ItemStack> items = NonNullList.withSize(18, ItemStack.EMPTY);
    private int scanTicker = 0;

    public CollectionNetBlockEntity() {
        super(ModBlockEntities.COLLECTION_NET);
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("block.raftcraft.collection_net");
    }

    @Override
    public @Nullable Container createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new CollectionNetScreenHandler(syncId, playerInventory, this);
    }

    @Override
    public void tick() {
        if (!(this.level instanceof ServerWorld)) return;
        ServerWorld sw = (ServerWorld) this.level;
        this.scanTicker++;
        if (this.scanTicker < 2) return;
        this.scanTicker = 0;

        AxisAlignedBB box = new AxisAlignedBB(this.worldPosition).inflate(0.85, 1.0, 0.85);

        List<FloatingDebrisEntity> debrisList = sw.getEntitiesOfClass(
                FloatingDebrisEntity.class, box, e -> !e.removed && !e.isHooked());
        for (FloatingDebrisEntity debris : debrisList) {
            debris.collectIntoInventory(sw, this);
        }

        List<ItemEntity> itemList = sw.getEntitiesOfClass(
                ItemEntity.class, box, e -> !e.removed);
        for (ItemEntity itemEntity : itemList) {
            ItemStack stack = itemEntity.getItem();
            ItemStack rem = FloatingDebrisEntity.insertIntoInv(this, stack);
            if (rem.isEmpty()) {
                itemEntity.remove();
            } else if (rem.getCount() < stack.getCount()) {
                itemEntity.setItem(rem);
            }
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ItemStackHelper.saveAllItems(tag, items);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        ItemStackHelper.loadAllItems(tag, items);
    }
}
