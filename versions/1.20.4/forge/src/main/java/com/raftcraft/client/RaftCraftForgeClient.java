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
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class RaftCraftForgeClient {
    private RaftCraftForgeClient() {}

    @SuppressWarnings({"deprecation", "removal"})
    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            RaftCraftClientCommon.initClient();
            RaftCraftClientCommon.registerItemProperties();

            RenderType cutout = RenderType.cutout();
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.COLLECTION_NET, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.WATER_PURIFIER, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.GRILL, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.ANCHOR, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SAIL, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PALM_LEAVES, cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.PALM_SAPLING, cutout);

            MenuScreens.register(ModScreenHandlers.COLLECTION_NET, CollectionNetScreen::new);
            MenuScreens.register(ModScreenHandlers.WATER_PURIFIER, WaterPurifierScreen::new);
            MenuScreens.register(ModScreenHandlers.GRILL, GrillScreen::new);
        }));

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

        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAbove(
                VanillaGuiOverlay.FOOD_LEVEL.id(),
                "thirst_bar",
                (gui, graphics, partialTick, width, height) -> ThirstHudOverlay.renderHud(graphics)
        ));

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                RaftCraftClientCommon.onClientTick(Minecraft.getInstance());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) ->
                RaftCraftClientCommon.onDisconnect(Minecraft.getInstance()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && ShowcaseTestRunner.isEnabled()) {
                Minecraft client = Minecraft.getInstance();
                if (client.screen == null && client.level != null) {
                    ShowcaseTestRunner.onHudRender(client);
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            if (ShowcaseTestRunner.isEnabled()) {
                ShowcaseTestRunner.onScreenRender(Minecraft.getInstance());
            }
        });
    }
}
