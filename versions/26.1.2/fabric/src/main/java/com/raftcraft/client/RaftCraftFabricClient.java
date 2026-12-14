package com.raftcraft.client;

import com.raftcraft.Constants;
import com.raftcraft.client.hud.ThirstHudOverlay;
import com.raftcraft.client.render.*;
import com.raftcraft.client.screen.CollectionNetScreen;
import com.raftcraft.client.screen.GrillScreen;
import com.raftcraft.client.screen.WaterPurifierScreen;
import com.raftcraft.client.test.ShowcaseTestRunner;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModScreenHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class RaftCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RaftCraftClientCommon.initClient();

        MenuScreens.register(ModScreenHandlers.COLLECTION_NET, CollectionNetScreen::new);
        MenuScreens.register(ModScreenHandlers.WATER_PURIFIER, WaterPurifierScreen::new);
        MenuScreens.register(ModScreenHandlers.GRILL, GrillScreen::new);

        HudElementRegistry.addLast(Constants.id("thirst_hud"), (graphics, tickCounter) -> {
            ThirstHudOverlay.renderHud(graphics);
            ShowcaseTestRunner.onHudRender(Minecraft.getInstance());
        });

        ClientPlayNetworking.registerGlobalReceiver(RaftPayloads.ThirstSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ClientWorldState.setThirst(payload.thirst())));

        ClientPlayNetworking.registerGlobalReceiver(RaftPayloads.IslandTargetPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ClientWorldState.setIslandTarget(
                        payload.hasIsland(), payload.center(), payload.anchored())));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                RaftCraftClientCommon.onDisconnect(client));

        ModelLayerRegistry.registerModelLayer(FloatingDebrisEntityRenderer.MODEL_LAYER, FloatingDebrisEntityModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(SharkEntityRenderer.MODEL_LAYER, SharkEntityModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(PlanterBoxBlockEntityRenderer.MODEL_LAYER, PlanterBoxBlockEntityRenderer::createLayer);

        EntityRendererRegistry.register(ModEntities.FLOATING_DEBRIS, FloatingDebrisEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SCRAP_HOOK, ScrapHookEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHARK, SharkEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.DEEP_GUARDIAN_BOSS, DeepGuardianBossRenderer::new);

        BlockEntityRenderers.register(ModBlockEntities.PLANTER_BOX, PlanterBoxBlockEntityRenderer::new);
        RaftCraftClientCommon.registerItemProperties();

        ClientTickEvents.END_CLIENT_TICK.register(RaftCraftClientCommon::onClientTick);

        if (ShowcaseTestRunner.isEnabled()) {
            ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                    ScreenEvents.afterExtract(screen).register((s, graphics, mx, my, delta) ->
                            ShowcaseTestRunner.onScreenRender(client)));
        }
    }
}
