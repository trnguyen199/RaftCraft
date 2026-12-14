package com.raftcraft.client.hud;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.raftcraft.Constants;
import com.raftcraft.client.ClientWorldState;
import com.raftcraft.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.util.ResourceLocation;

/**
 * Draws the 10-droplet Thirst Bar right above the vanilla Hunger Bar.
 */
public final class ThirstHudOverlay {
    private static final ResourceLocation THIRST_ICONS = Constants.id("textures/gui/thirst_icons.png");

    private ThirstHudOverlay() {}

    public static void renderHud(MatrixStack matrixStack) {
        Minecraft client = Minecraft.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hideGui) return;
        if (player.isCreative() || player.isSpectator()) return;

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();

        int right = width / 2 + 91;
        int top = height - 49;
        if (player.getAirSupply() < player.getMaxAirSupply()) {
            top -= 10;
        }

        int thirst = ClientWorldState.getThirst();
        boolean dehydrated = player.hasEffect(ModEffects.dehydrationHolder());
        int vOffset = dehydrated ? 9 : 0;

        client.getTextureManager().bind(THIRST_ICONS);
        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            int y = top;
            if (thirst <= 4 && (client.gui.getGuiTicks() % (thirst * 3 + 2)) == 0) {
                y += (i % 2 == 0) ? -1 : 1;
            }

            AbstractGui.blit(matrixStack, x, y, 0f, vOffset, 9, 9, 27, 18);

            int threshold = i * 2 + 1;
            if (thirst > threshold) {
                AbstractGui.blit(matrixStack, x, y, 18f, vOffset, 9, 9, 27, 18);
            } else if (thirst == threshold) {
                AbstractGui.blit(matrixStack, x, y, 9f, vOffset, 9, 9, 27, 18);
            }
        }
    }
}
