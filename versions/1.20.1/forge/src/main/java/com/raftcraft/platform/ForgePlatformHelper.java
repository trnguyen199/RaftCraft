package com.raftcraft.platform;

import com.raftcraft.Constants;
import com.raftcraft.client.ClientWorldState;
import com.raftcraft.client.RaftCraftClientCommon;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.platform.services.IPlatformHelper;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public class ForgePlatformHelper implements IPlatformHelper {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Constants.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static boolean networkingInitialized = false;

    public static synchronized void initNetworking() {
        if (networkingInitialized) return;
        networkingInitialized = true;

        CHANNEL.registerMessage(
                0,
                RaftPayloads.ThirstSyncPayload.class,
                RaftPayloads.ThirstSyncPayload::encode,
                RaftPayloads.ThirstSyncPayload::decode,
                (RaftPayloads.ThirstSyncPayload payload, Supplier<NetworkEvent.Context> ctxSupplier) -> {
                    NetworkEvent.Context ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> ClientWorldState.setThirst(payload.thirst()));
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                1,
                RaftPayloads.IslandTargetPayload.class,
                RaftPayloads.IslandTargetPayload::encode,
                RaftPayloads.IslandTargetPayload::decode,
                (RaftPayloads.IslandTargetPayload payload, Supplier<NetworkEvent.Context> ctxSupplier) -> {
                    NetworkEvent.Context ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> ClientWorldState.setIslandTarget(payload.hasIsland(), payload.center(), payload.anchored()));
                    ctx.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    @Override
    public String getPlatformName() {
        return "Forge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public void sendThirstSync(ServerPlayer player, int thirst) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RaftPayloads.ThirstSyncPayload(thirst));
    }

    @Override
    public void sendIslandTarget(ServerPlayer player, boolean hasIsland, BlockPos center, boolean anchored) {
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new RaftPayloads.IslandTargetPayload(
                        hasIsland,
                        center == null ? BlockPos.ZERO : center,
                        anchored
                )
        );
    }

    @Override
    public Item createSpawnEgg(Supplier<? extends EntityType<? extends Mob>> entityType, int primaryColor, int secondaryColor, Item.Properties properties) {
        return new ForgeSpawnEggItem(entityType, primaryColor, secondaryColor, properties);
    }

    @Override
    public CreativeModeTab createCreativeTab(Component title, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator entries) {
        return CreativeModeTab.builder()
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
