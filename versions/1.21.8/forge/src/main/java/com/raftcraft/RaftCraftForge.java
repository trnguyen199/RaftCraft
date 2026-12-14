package com.raftcraft;

import com.raftcraft.client.RaftCraftForgeClient;
import com.raftcraft.platform.ForgePlatformHelper;
import com.raftcraft.registry.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Constants.MOD_ID)
public class RaftCraftForge {
    public RaftCraftForge(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();

        ForgePlatformHelper.initNetworking();

        RegisterEvent.getBus(modBus).addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(Registries.MOB_EFFECT)) {
                ModEffects.register((id, val) -> event.register(Registries.MOB_EFFECT, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.BLOCK)) {
                ModBlocks.register((id, val) -> event.register(Registries.BLOCK, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.ENTITY_TYPE)) {
                ModEntities.register((id, val) -> event.register(Registries.ENTITY_TYPE, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.BLOCK_ENTITY_TYPE)) {
                ModBlockEntities.register((id, val) -> event.register(Registries.BLOCK_ENTITY_TYPE, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.MENU)) {
                ModScreenHandlers.register((id, val) -> event.register(Registries.MENU, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.ITEM)) {
                ModItems.register((id, val) -> event.register(Registries.ITEM, id, () -> val));
            } else if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
                ModItems.registerCreativeTab((id, val) -> event.register(Registries.CREATIVE_MODE_TAB, id, () -> val));
            }
        });

        EntityAttributeCreationEvent.getBus(modBus).addListener((EntityAttributeCreationEvent event) ->
                ModEntities.registerAttributes((type, builder) -> event.put(type, builder.build())));

        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent e) ->
                RaftCraftCommon.registerCommands(e.getDispatcher()));
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerJoin(sp);
            }
        });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerDisconnect(sp);
            }
        });
        PlayerEvent.PlayerRespawnEvent.BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerRespawn(sp, e.isEndConquered());
            }
        });
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerChangedDimension(sp);
            }
        });
        PlayerWakeUpEvent.BUS.addListener((PlayerWakeUpEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onStopSleeping(sp);
            }
        });
        PlayerInteractEvent.RightClickItem.BUS.addListener((PlayerInteractEvent.RightClickItem e) -> {
            var res = RaftCraftCommon.onUseItem(e.getEntity(), e.getLevel(), e.getHand());
            if (res.consumesAction()) {
                e.setCancellationResult(res);
                return true;
            }
            return false;
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post e) ->
                RaftCraftCommon.onServerTick(e.getServer()));
        TickEvent.LevelTickEvent.Post.BUS.addListener((TickEvent.LevelTickEvent.Post e) -> {
            if (e.level instanceof ServerLevel sw) {
                RaftCraftCommon.onLevelTick(sw);
            }
        });

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RaftCraftForgeClient.register(modBus);
        }

        RaftCraftCommon.init();
    }
}
