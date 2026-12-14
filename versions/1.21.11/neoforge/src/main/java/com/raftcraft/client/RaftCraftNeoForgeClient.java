package com.raftcraft.client;

import com.raftcraft.Constants;
import com.raftcraft.client.hud.ThirstHudOverlay;
import com.raftcraft.client.render.*;
import com.raftcraft.client.screen.CollectionNetScreen;
import com.raftcraft.client.screen.GrillScreen;
import com.raftcraft.client.screen.WaterPurifierScreen;
import com.raftcraft.client.test.ShowcaseTestRunner;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModScreenHandlers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class RaftCraftNeoForgeClient {
    @SuppressWarnings("deprecation")
    public RaftCraftNeoForgeClient(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            RaftCraftClientCommon.initClient();
            RaftCraftClientCommon.registerItemProperties();

            ChunkSectionLayer cutout = ChunkSectionLayer.CUTOUT;
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.COLLECTION_NET, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WATER_PURIFIER, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.GRILL, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ANCHOR, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SAIL, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PALM_LEAVES, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PALM_SAPLING, cutout);
        }));

        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModScreenHandlers.COLLECTION_NET, CollectionNetScreen::new);
            event.register(ModScreenHandlers.WATER_PURIFIER, WaterPurifierScreen::new);
            event.register(ModScreenHandlers.GRILL, GrillScreen::new);
        });

        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(FloatingDebrisEntityRenderer.MODEL_LAYER, FloatingDebrisEntityModel::createBodyLayer);
            event.registerLayerDefinition(SharkEntityRenderer.MODEL_LAYER, SharkEntityModel::createBodyLayer);
            event.registerLayerDefinition(PlanterBoxBlockEntityRenderer.MODEL_LAYER, PlanterBoxBlockEntityRenderer::createLayer);
        });

        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModEntities.FLOATING_DEBRIS, FloatingDebrisEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.SCRAP_HOOK, ScrapHookEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.SHARK, SharkEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.DEEP_GUARDIAN_BOSS, DeepGuardianBossRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.PLANTER_BOX, PlanterBoxBlockEntityRenderer::new);
        });

        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(
                VanillaGuiLayers.FOOD_LEVEL,
                Constants.id("thirst_bar"),
                (graphics, deltaTracker) -> ThirstHudOverlay.renderHud(graphics)
        ));

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) ->
                RaftCraftClientCommon.onClientTick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                RaftCraftClientCommon.onDisconnect(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> {
            if (ShowcaseTestRunner.isEnabled()) {
                ShowcaseTestRunner.onHudRender(Minecraft.getInstance());
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            if (ShowcaseTestRunner.isEnabled()) {
                ShowcaseTestRunner.onScreenRender(Minecraft.getInstance());
            }
        });
    }
}
