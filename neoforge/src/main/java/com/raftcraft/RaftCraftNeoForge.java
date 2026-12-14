package com.raftcraft;

import com.raftcraft.client.ClientWorldState;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Constants.MOD_ID)
public class RaftCraftNeoForge {
    public RaftCraftNeoForge(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> {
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

        modBus.addListener((EntityAttributeCreationEvent event) ->
                ModEntities.registerAttributes((type, builder) -> event.put(type, builder.build())));

        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(
                    RaftPayloads.ThirstSyncPayload.TYPE,
                    RaftPayloads.ThirstSyncPayload.CODEC,
                    (payload, ctx) -> ctx.enqueueWork(() -> ClientWorldState.setThirst(payload.thirst()))
            );
            registrar.playToClient(
                    RaftPayloads.IslandTargetPayload.TYPE,
                    RaftPayloads.IslandTargetPayload.CODEC,
                    (payload, ctx) -> ctx.enqueueWork(() -> ClientWorldState.setIslandTarget(
                            payload.hasIsland(), payload.center(), payload.anchored()))
            );
        });

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) ->
                RaftCraftCommon.registerCommands(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerJoin(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerDisconnect(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerRespawn(sp, e.isEndConquered());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onPlayerChangedDimension(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerWakeUpEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                RaftCraftCommon.onStopSleeping(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickItem e) -> {
            var res = RaftCraftCommon.onUseItem(e.getEntity(), e.getLevel(), e.getHand());
            if (res.getResult().consumesAction()) {
                e.setCanceled(true);
                e.setCancellationResult(res.getResult());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> RaftCraftCommon.onServerTick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel sw) {
                RaftCraftCommon.onLevelTick(sw);
            }
        });

        RaftCraftCommon.init();
    }
}
