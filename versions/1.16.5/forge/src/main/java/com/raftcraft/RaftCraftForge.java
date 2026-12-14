package com.raftcraft;

import com.raftcraft.client.RaftCraftForgeClient;
import com.raftcraft.platform.ForgePlatformHelper;
import com.raftcraft.registry.*;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.Item;
import net.minecraft.potion.Effect;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.ActionResult;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.gen.FlatGenerationSettings;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.world.gen.settings.DimensionStructuresSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.world.ForgeWorldType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

import java.util.Arrays;
import java.util.Optional;

@Mod(Constants.MOD_ID)
public class RaftCraftForge {
    public static ForgeWorldType RAFT_SURVIVAL_WORLD_TYPE;

    public RaftCraftForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgePlatformHelper.initNetworking();
        modBus.register(ModRegistryEvents.class);

        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) ->
                RaftCraftCommon.registerCommands(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayerEntity) {
                RaftCraftCommon.onPlayerJoin((ServerPlayerEntity) e.getPlayer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayerEntity) {
                RaftCraftCommon.onPlayerDisconnect((ServerPlayerEntity) e.getPlayer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayerEntity) {
                RaftCraftCommon.onPlayerRespawn((ServerPlayerEntity) e.getPlayer(), e.isEndConquered());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayerEntity) {
                RaftCraftCommon.onPlayerChangedDimension((ServerPlayerEntity) e.getPlayer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerWakeUpEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayerEntity) {
                RaftCraftCommon.onStopSleeping((ServerPlayerEntity) e.getPlayer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> {
            ActionResult<?> res = RaftCraftCommon.onUseItem(e.getPlayer(), e.getWorld(), e.getHand());
            if (res.getResult().consumesAction()) {
                e.setCanceled(true);
                e.setCancellationResult(res.getResult());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && ServerLifecycleHooks.getCurrentServer() != null) {
                RaftCraftCommon.onServerTick(ServerLifecycleHooks.getCurrentServer());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.WorldTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && e.world instanceof ServerWorld) {
                RaftCraftCommon.onLevelTick((ServerWorld) e.world);
            }
        });

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RaftCraftForgeClient.register(modBus);
        }

        RaftCraftCommon.init();
    }

    public static final class ModRegistryEvents {
        @SubscribeEvent
        public static void onRegisterEffects(RegistryEvent.Register<Effect> event) {
            ModEffects.register((id, val) -> {
                val.setRegistryName(id);
                event.getRegistry().register(val);
            });
        }

        @SubscribeEvent
        public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
            ModBlocks.register((id, val) -> event.getRegistry().register(val));
        }

        @SubscribeEvent
        public static void onRegisterEntities(RegistryEvent.Register<EntityType<?>> event) {
            ModEntities.register((id, val) -> event.getRegistry().register(val));
        }

        @SubscribeEvent
        public static void onRegisterTileEntities(RegistryEvent.Register<TileEntityType<?>> event) {
            ModBlockEntities.register((id, val) -> event.getRegistry().register(val));
        }

        @SubscribeEvent
        public static void onRegisterContainers(RegistryEvent.Register<ContainerType<?>> event) {
            ModScreenHandlers.register((id, val) -> event.getRegistry().register(val));
        }

        @SubscribeEvent
        public static void onRegisterItems(RegistryEvent.Register<Item> event) {
            ModItems.register((id, val) -> event.getRegistry().register(val));
        }

        @SubscribeEvent
        public static void onRegisterWorldTypes(RegistryEvent.Register<ForgeWorldType> event) {
            RAFT_SURVIVAL_WORLD_TYPE = new ForgeWorldType((biomeRegistry, settingsRegistry, seed) -> {
                FlatGenerationSettings settings = new FlatGenerationSettings(
                        biomeRegistry,
                        new DimensionStructuresSettings(false),
                        Arrays.asList(
                                new FlatLayerInfo(1, Blocks.BEDROCK),
                                new FlatLayerInfo(8, Blocks.SAND),
                                new FlatLayerInfo(54, Blocks.WATER)
                        ),
                        false,
                        false,
                        Optional.of(() -> biomeRegistry.getOrThrow(Biomes.WARM_OCEAN))
                );
                return new FlatChunkGenerator(settings);
            });
            RAFT_SURVIVAL_WORLD_TYPE.setRegistryName(Constants.id("raft_survival"));
            event.getRegistry().register(RAFT_SURVIVAL_WORLD_TYPE);
        }

        @SubscribeEvent
        public static void onEntityAttributes(EntityAttributeCreationEvent event) {
            ModEntities.registerAttributes((type, builder) -> event.put(type, builder.build()));
        }
    }
}
