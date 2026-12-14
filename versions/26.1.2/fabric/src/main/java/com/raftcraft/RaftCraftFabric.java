package com.raftcraft;

import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

public class RaftCraftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ModEffects.register((id, val) -> Registry.register(BuiltInRegistries.MOB_EFFECT, id, val));
        ModBlocks.register((id, val) -> Registry.register(BuiltInRegistries.BLOCK, id, val));
        ModEntities.register((id, val) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, id, val));
        ModEntities.registerAttributes(FabricDefaultAttributeRegistry::register);
        ModBlockEntities.register((id, val) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, val));
        ModScreenHandlers.register((id, val) -> Registry.register(BuiltInRegistries.MENU, id, val));
        ModItems.register((id, val) -> Registry.register(BuiltInRegistries.ITEM, id, val));
        ModItems.registerCreativeTab((id, val) -> Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, val));

        PayloadTypeRegistry.clientboundPlay().register(RaftPayloads.ThirstSyncPayload.TYPE, RaftPayloads.ThirstSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RaftPayloads.IslandTargetPayload.TYPE, RaftPayloads.IslandTargetPayload.CODEC);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                RaftCraftCommon.registerCommands(dispatcher));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                RaftCraftCommon.onPlayerJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                RaftCraftCommon.onPlayerDisconnect(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                RaftCraftCommon.onPlayerRespawn(newPlayer, alive));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) ->
                RaftCraftCommon.onPlayerChangedDimension(player));
        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayer sp) {
                RaftCraftCommon.onStopSleeping(sp);
            }
        });
        UseItemCallback.EVENT.register(RaftCraftCommon::onUseItem);
        ServerTickEvents.END_SERVER_TICK.register(RaftCraftCommon::onServerTick);
        ServerTickEvents.END_LEVEL_TICK.register(RaftCraftCommon::onLevelTick);

        RaftCraftCommon.init();
    }
}
