package com.raftcraft.block.entity;

import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.screen.CollectionNetScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 18-slot Collection Net BlockEntity that captures drifting debris and items on contact.
 */
public class CollectionNetBlockEntity extends BlockEntity implements ImplementedInventory, MenuProvider {
    private final NonNullList<ItemStack> items = NonNullList.withSize(18, ItemStack.EMPTY);
    private int scanTicker = 0;

    public CollectionNetBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COLLECTION_NET, pos, state);
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.raftcraft.collection_net");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new CollectionNetScreenHandler(syncId, playerInventory, this);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CollectionNetBlockEntity net) {
        if (!(level instanceof ServerLevel sw)) return;
        net.scanTicker++;
        if (net.scanTicker < 2) return;
        net.scanTicker = 0;

        AABB box = new AABB(pos).inflate(0.85, 1.0, 0.85);

        List<FloatingDebrisEntity> debrisList = sw.getEntitiesOfClass(
                FloatingDebrisEntity.class, box, e -> !e.isRemoved() && !e.isHooked());
        for (FloatingDebrisEntity debris : debrisList) {
            debris.collectIntoInventory(sw, net);
        }

        List<ItemEntity> itemList = sw.getEntitiesOfClass(
                ItemEntity.class, box, e -> !e.isRemoved());
        for (ItemEntity itemEntity : itemList) {
            ItemStack stack = itemEntity.getItem();
            ItemStack rem = FloatingDebrisEntity.insertIntoInv(net, stack);
            if (rem.isEmpty()) {
                itemEntity.discard();
            } else if (rem.getCount() < stack.getCount()) {
                itemEntity.setItem(rem);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ContainerHelper.loadAllItems(tag, items, registries);
    }
}
