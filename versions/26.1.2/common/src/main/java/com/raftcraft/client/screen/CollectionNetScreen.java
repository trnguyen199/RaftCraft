package com.raftcraft.client.screen;

import com.raftcraft.Constants;
import com.raftcraft.screen.CollectionNetScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class CollectionNetScreen extends AbstractContainerScreen<CollectionNetScreenHandler> {
    private static final Identifier TEXTURE = Constants.id("textures/gui/collection_net.png");

    public CollectionNetScreen(CollectionNetScreenHandler menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 150);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
    }
}
