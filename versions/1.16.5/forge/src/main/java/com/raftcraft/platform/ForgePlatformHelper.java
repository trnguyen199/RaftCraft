package com.raftcraft.platform;

import com.raftcraft.Constants;
import com.raftcraft.client.ClientWorldState;
import com.raftcraft.client.RaftCraftClientCommon;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.platform.services.IPlatformHelper;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemModelsProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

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
    public void sendThirstSync(ServerPlayerEntity player, int thirst) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RaftPayloads.ThirstSyncPayload(thirst));
    }

    @Override
    public void sendIslandTarget(ServerPlayerEntity player, boolean hasIsland, BlockPos center, boolean anchored) {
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
    public Item createSpawnEgg(Supplier<? extends EntityType<? extends MobEntity>> entityType, int primaryColor, int secondaryColor, Item.Properties properties) {
        return new ForgeSpawnEggItem(entityType, primaryColor, secondaryColor, properties);
    }

    @Override
    @SuppressWarnings("ConstantConditions")
    public <T extends TileEntity> TileEntityType<T> createBlockEntityType(Supplier<T> factory, Block... blocks) {
        return TileEntityType.Builder.of(factory, blocks).build(null);
    }

    @Override
    public <T extends Container> ContainerType<T> createMenuType(BiFunction<Integer, PlayerInventory, T> factory) {
        return IForgeContainerType.create((windowId, inv, data) -> factory.apply(windowId, inv));
    }

    @Override
    public void registerCompassAnglePredicate(Item item) {
        ItemModelsProperties.register(item, new ResourceLocation("angle"),
                (stack, level, entity) -> RaftCraftClientCommon.getSignalCompassAngle(stack, level, entity, 0));
    }
}
