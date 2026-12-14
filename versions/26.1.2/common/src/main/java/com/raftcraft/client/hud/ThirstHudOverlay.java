package com.raftcraft.client.hud;

import com.raftcraft.Constants;
import com.raftcraft.client.ClientWorldState;
import com.raftcraft.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Draws the 10-droplet Thirst Bar right above the vanilla Hunger Bar.
 */
public final class ThirstHudOverlay {
    private static final Identifier THIRST_ICONS = Constants.id("textures/gui/thirst_icons.png");

    private ThirstHudOverlay() {}

    public static void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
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

        for (int i = 0; i < 10; i++) {
            int x = right - i * 8 - 9;
            int y = top;
            if (thirst <= 4 && (client.gui.getGuiTicks() % (thirst * 3 + 2)) == 0) {
                y += (i % 2 == 0) ? -1 : 1;
            }

            // Background empty droplet (u=0)
            graphics.blit(RenderPipelines.GUI_TEXTURED, THIRST_ICONS, x, y, 0, vOffset, 9, 9, 27, 18);

            int threshold = i * 2 + 1;
            if (thirst > threshold) {
                // Full droplet (u=18)
                graphics.blit(RenderPipelines.GUI_TEXTURED, THIRST_ICONS, x, y, 18, vOffset, 9, 9, 27, 18);
            } else if (thirst == threshold) {
                // Half droplet (u=9)
                graphics.blit(RenderPipelines.GUI_TEXTURED, THIRST_ICONS, x, y, 9, vOffset, 9, 9, 27, 18);
            }
        }
    }
}
