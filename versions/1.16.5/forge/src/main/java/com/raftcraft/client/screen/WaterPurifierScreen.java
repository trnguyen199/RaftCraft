package com.raftcraft.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.raftcraft.Constants;
import com.raftcraft.screen.WaterPurifierScreenHandler;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

public class WaterPurifierScreen extends ContainerScreen<WaterPurifierScreenHandler> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/gui/water_purifier.png");

    public WaterPurifierScreen(WaterPurifierScreenHandler menu, PlayerInventory playerInventory, ITextComponent title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(MatrixStack matrixStack, float partialTick, int mouseX, int mouseY) {
        if (this.minecraft != null) {
            this.minecraft.getTextureManager().bind(TEXTURE);
        }
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        blit(matrixStack, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        if (this.menu.isBurning()) {
            int flame = this.menu.getBurnProgress(13);
            blit(matrixStack, x + 56, y + 36 + 12 - flame, 176, 12 - flame, 14, flame + 1, 256, 256);
        }
        int progress = this.menu.getCookProgress(24);
        blit(matrixStack, x + 79, y + 34, 176, 14, progress + 1, 16, 256, 256);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(matrixStack);
        super.render(matrixStack, mouseX, mouseY, partialTick);
        this.renderTooltip(matrixStack, mouseX, mouseY);
    }
}
