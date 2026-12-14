package com.raftcraft.platform.services;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiFunction;
import java.util.function.Supplier;

public interface IPlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    void sendThirstSync(ServerPlayerEntity player, int thirst);

    void sendIslandTarget(ServerPlayerEntity player, boolean hasIsland, BlockPos center, boolean anchored);

    Item createSpawnEgg(Supplier<? extends EntityType<? extends MobEntity>> entityType, int primaryColor, int secondaryColor, Item.Properties properties);

    <T extends TileEntity> TileEntityType<T> createBlockEntityType(Supplier<T> factory, Block... blocks);

    <T extends Container> ContainerType<T> createMenuType(BiFunction<Integer, PlayerInventory, T> factory);

    void registerCompassAnglePredicate(Item item);
}
