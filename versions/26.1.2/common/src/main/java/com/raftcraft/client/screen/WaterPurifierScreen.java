package com.raftcraft.client.screen;

import com.raftcraft.Constants;
import com.raftcraft.screen.WaterPurifierScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class WaterPurifierScreen extends AbstractContainerScreen<WaterPurifierScreenHandler> {
    private static final Identifier TEXTURE = Constants.id("textures/gui/water_purifier.png");

    public WaterPurifierScreen(WaterPurifierScreenHandler menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        if (this.menu.isBurning()) {
            int flame = this.menu.getBurnProgress(13);
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 56, y + 36 + 12 - flame, 176, 12 - flame, 14, flame + 1, 256, 256);
        }
        int progress = this.menu.getCookProgress(24);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 79, y + 34, 176, 14, progress + 1, 16, 256, 256);
    }
}
