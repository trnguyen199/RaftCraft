package com.raftcraft.platform;

import com.raftcraft.client.RaftCraftClientCommon;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.platform.services.IPlatformHelper;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;
import java.util.function.Supplier;

public class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public void sendThirstSync(ServerPlayer player, int thirst) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        new RaftPayloads.ThirstSyncPayload(thirst).encode(buf);
        ServerPlayNetworking.send(player, RaftPayloads.THIRST_CHANNEL, buf);
    }

    @Override
    public void sendIslandTarget(ServerPlayer player, boolean hasIsland, BlockPos center, boolean anchored) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        new RaftPayloads.IslandTargetPayload(
                hasIsland,
                center == null ? BlockPos.ZERO : center,
                anchored
        ).encode(buf);
        ServerPlayNetworking.send(player, RaftPayloads.ISLAND_CHANNEL, buf);
    }

    @Override
    public Item createSpawnEgg(Supplier<? extends EntityType<? extends Mob>> entityType, int primaryColor, int secondaryColor, Item.Properties properties) {
        return new SpawnEggItem(entityType.get(), primaryColor, secondaryColor, properties);
    }

    @Override
    public CreativeModeTab createCreativeTab(Component title, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator entries) {
        return FabricItemGroup.builder()
                .title(title)
                .icon(icon)
                .displayItems(entries)
                .build();
    }

    @Override
    @SuppressWarnings("ConstantConditions")
    public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
        return BlockEntityType.Builder.of(factory::apply, blocks).build(null);
    }

    @Override
    public <T extends AbstractContainerMenu> MenuType<T> createMenuType(BiFunction<Integer, Inventory, T> factory) {
        return new MenuType<>(factory::apply, FeatureFlags.VANILLA_SET);
    }

    @Override
    public void registerCompassAnglePredicate(Item item) {
        ItemProperties.register(item, new ResourceLocation("angle"),
                RaftCraftClientCommon::getSignalCompassAngle);
    }
}
