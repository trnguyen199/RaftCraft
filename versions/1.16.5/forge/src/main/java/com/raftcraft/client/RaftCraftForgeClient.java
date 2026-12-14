package com.raftcraft.client;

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
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class RaftCraftForgeClient {
    private RaftCraftForgeClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> {
            RenderingRegistry.registerEntityRenderingHandler(ModEntities.FLOATING_DEBRIS, FloatingDebrisEntityRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(ModEntities.SCRAP_HOOK, ScrapHookEntityRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(ModEntities.SHARK, SharkEntityRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(ModEntities.DEEP_GUARDIAN_BOSS, DeepGuardianBossRenderer::new);

            event.enqueueWork(() -> {
                RaftCraftClientCommon.initClient();
                RaftCraftClientCommon.registerItemProperties();

                RenderType cutout = RenderType.cutout();
                RenderTypeLookup.setRenderLayer(ModBlocks.COLLECTION_NET, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.WATER_PURIFIER, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.GRILL, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.ANCHOR, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.SAIL, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.PALM_LEAVES, cutout);
                RenderTypeLookup.setRenderLayer(ModBlocks.PALM_SAPLING, cutout);

                ScreenManager.register(ModScreenHandlers.COLLECTION_NET, CollectionNetScreen::new);
                ScreenManager.register(ModScreenHandlers.WATER_PURIFIER, WaterPurifierScreen::new);
                ScreenManager.register(ModScreenHandlers.GRILL, GrillScreen::new);

                ClientRegistry.bindTileEntityRenderer(ModBlockEntities.PLANTER_BOX, PlanterBoxBlockEntityRenderer::new);
            });
        });

        MinecraftForge.EVENT_BUS.addListener((RenderGameOverlayEvent.Post event) -> {
            if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
                ThirstHudOverlay.renderHud(event.getMatrixStack());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                RaftCraftClientCommon.onClientTick(Minecraft.getInstance());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggedOutEvent event) ->
                RaftCraftClientCommon.onDisconnect(Minecraft.getInstance()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && ShowcaseTestRunner.isEnabled()) {
                Minecraft client = Minecraft.getInstance();
                if (client.screen == null && client.level != null) {
                    ShowcaseTestRunner.onHudRender(client);
                }
            }
        });
        MinecraftForge.EVENT_BUS.addListener((GuiScreenEvent.DrawScreenEvent.Post event) -> {
            if (ShowcaseTestRunner.isEnabled()) {
                ShowcaseTestRunner.onScreenRender(Minecraft.getInstance());
            }
        });
    }
}
