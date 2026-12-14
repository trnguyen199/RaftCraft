package com.raftcraft.client;

import com.raftcraft.client.hud.ThirstHudOverlay;
import com.raftcraft.client.render.*;
import com.raftcraft.client.screen.CollectionNetScreen;
import com.raftcraft.client.screen.GrillScreen;
import com.raftcraft.client.screen.WaterPurifierScreen;
import com.raftcraft.client.test.ShowcaseTestRunner;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModScreenHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class RaftCraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RaftCraftClientCommon.initClient();

        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                ModBlocks.COLLECTION_NET,
                ModBlocks.WATER_PURIFIER,
                ModBlocks.GRILL,
                ModBlocks.ANCHOR,
                ModBlocks.SAIL,
                ModBlocks.PALM_LEAVES,
                ModBlocks.PALM_SAPLING);

        MenuScreens.register(ModScreenHandlers.COLLECTION_NET, CollectionNetScreen::new);
        MenuScreens.register(ModScreenHandlers.WATER_PURIFIER, WaterPurifierScreen::new);
        MenuScreens.register(ModScreenHandlers.GRILL, GrillScreen::new);

        HudRenderCallback.EVENT.register((graphics, tickDelta) -> {
            ThirstHudOverlay.renderHud(graphics);
            ShowcaseTestRunner.onHudRender(Minecraft.getInstance());
        });

        ClientPlayNetworking.registerGlobalReceiver(RaftPayloads.THIRST_CHANNEL, (client, handler, buf, responseSender) -> {
            var payload = RaftPayloads.ThirstSyncPayload.decode(buf);
            client.execute(() -> ClientWorldState.setThirst(payload.thirst()));
        });

        ClientPlayNetworking.registerGlobalReceiver(RaftPayloads.ISLAND_CHANNEL, (client, handler, buf, responseSender) -> {
            var payload = RaftPayloads.IslandTargetPayload.decode(buf);
            client.execute(() -> ClientWorldState.setIslandTarget(
                    payload.hasIsland(), payload.center(), payload.anchored()));
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                RaftCraftClientCommon.onDisconnect(client));

        EntityModelLayerRegistry.registerModelLayer(FloatingDebrisEntityRenderer.MODEL_LAYER, FloatingDebrisEntityModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(SharkEntityRenderer.MODEL_LAYER, SharkEntityModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(PlanterBoxBlockEntityRenderer.MODEL_LAYER, PlanterBoxBlockEntityRenderer::createLayer);

        EntityRendererRegistry.register(ModEntities.FLOATING_DEBRIS, FloatingDebrisEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SCRAP_HOOK, ScrapHookEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHARK, SharkEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.DEEP_GUARDIAN_BOSS, DeepGuardianBossRenderer::new);

        BlockEntityRenderers.register(ModBlockEntities.PLANTER_BOX, PlanterBoxBlockEntityRenderer::new);
        RaftCraftClientCommon.registerItemProperties();

        ClientTickEvents.END_CLIENT_TICK.register(RaftCraftClientCommon::onClientTick);

        if (ShowcaseTestRunner.isEnabled()) {
            ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                    ScreenEvents.afterRender(screen).register((s, graphics, mx, my, delta) ->
                            ShowcaseTestRunner.onScreenRender(client)));
        }
    }
}
