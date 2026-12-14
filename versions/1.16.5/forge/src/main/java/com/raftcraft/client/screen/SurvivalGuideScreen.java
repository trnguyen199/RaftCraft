package com.raftcraft.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.raftcraft.Constants;
import com.raftcraft.registry.ModItems;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.List;

/**
 * Illustrated, standalone 256x192 leather-bound Survival Guide screen (non-pausing in multiplayer).
 */
public class SurvivalGuideScreen extends Screen {
    private static final ResourceLocation BOOK_TEXTURE = Constants.id("textures/gui/guide_book.png");
    private static final int BOOK_W = 256;
    private static final int BOOK_H = 192;

    private int currentChapter = 0;
    private int recipePage = 0;
    private final Button[] tabButtons = new Button[4];

    public SurvivalGuideScreen() {
        super(new TranslationTextComponent("item.raftcraft.survival_guide"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int left = (this.width - BOOK_W) / 2;
        int top = (this.height - BOOK_H) / 2;

        String[] tabKeys = {
                "gui.raftcraft.guide.tab.raft",
                "gui.raftcraft.guide.tab.water",
                "gui.raftcraft.guide.tab.shark",
                "gui.raftcraft.guide.tab.islands"
        };

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            tabButtons[i] = this.addButton(new Button(left + 6 + i * 62, top + BOOK_H + 4, 58, 20,
                    new TranslationTextComponent(tabKeys[i]), btn -> {
                currentChapter = idx;
                recipePage = 0;
                refreshTabStates();
            }));
        }

        this.addButton(new Button(left + 148, top + 154, 22, 18, new StringTextComponent("<"), btn ->
                recipePage = (recipePage + getRecipeCount(currentChapter) - 1) % getRecipeCount(currentChapter)));

        this.addButton(new Button(left + 214, top + 154, 22, 18, new StringTextComponent(">"), btn ->
                recipePage = (recipePage + 1) % getRecipeCount(currentChapter)));

        this.addButton(new Button(left + BOOK_W - 22, top + 8, 14, 14, new StringTextComponent("X"), btn -> this.onClose()));

        refreshTabStates();
    }

    private void refreshTabStates() {
        for (int i = 0; i < 4; i++) {
            if (tabButtons[i] != null) {
                tabButtons[i].active = (i != currentChapter);
            }
        }
    }

    private static int getRecipeCount(int chapter) {
        switch (chapter) {
            case 0: return 2;
            case 1: return 3;
            case 2: return 2;
            default: return 3;
        }
    }

    @Override
    public void renderBackground(MatrixStack graphics) {
        super.renderBackground(graphics);
        if (this.minecraft != null) {
            this.minecraft.getTextureManager().bind(BOOK_TEXTURE);
        }
        int left = (this.width - BOOK_W) / 2;
        int top = (this.height - BOOK_H) / 2;
        AbstractGui.blit(graphics, left, top, 0f, 0f, BOOK_W, BOOK_H, 256, 256);
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (this.width - BOOK_W) / 2;
        int top = (this.height - BOOK_H) / 2;

        String titleKey;
        String bodyKey;
        String tipKey;
        switch (currentChapter) {
            case 0:
                titleKey = "gui.raftcraft.guide.title.raft";
                bodyKey = "gui.raftcraft.guide.body.raft";
                tipKey = "gui.raftcraft.guide.tip.raft";
                break;
            case 1:
                titleKey = "gui.raftcraft.guide.title.water";
                bodyKey = "gui.raftcraft.guide.body.water";
                tipKey = "gui.raftcraft.guide.tip.water";
                break;
            case 2:
                titleKey = "gui.raftcraft.guide.title.shark";
                bodyKey = "gui.raftcraft.guide.body.shark";
                tipKey = "gui.raftcraft.guide.tip.shark";
                break;
            default:
                titleKey = "gui.raftcraft.guide.title.islands";
                bodyKey = "gui.raftcraft.guide.body.islands";
                tipKey = "gui.raftcraft.guide.tip.islands";
                break;
        }

        this.font.draw(graphics, new TranslationTextComponent(titleKey), left + 18, top + 16, 0x4A260D);
        AbstractGui.fill(graphics, left + 18, top + 27, left + 120, top + 28, 0xFFB89B6A);

        List<IReorderingProcessor> lines = this.font.split(new TranslationTextComponent(bodyKey), 102);
        int ty = top + 34;
        for (IReorderingProcessor line : lines) {
            if (ty > top + 126) break;
            this.font.draw(graphics, line, left + 18, ty, 0x3D2B1A);
            ty += 10;
        }

        AbstractGui.fill(graphics, left + 16, top + 132, left + 122, top + 174, 0x33A88652);
        List<IReorderingProcessor> tipLines = this.font.split(new TranslationTextComponent(tipKey), 98);
        int tipY = top + 136;
        for (IReorderingProcessor tl : tipLines) {
            if (tipY > top + 166) break;
            this.font.draw(graphics, tl, left + 19, tipY, 0x5C3A16);
            tipY += 9;
        }

        drawChapterRecipe(graphics, left + 144, top + 16, mouseX, mouseY);
    }

    private void drawChapterRecipe(MatrixStack graphics, int rx, int ry, int mouseX, int mouseY) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) grid[i] = ItemStack.EMPTY;
        ItemStack output;
        String labelKey;

        int page = recipePage % getRecipeCount(currentChapter);
        switch (currentChapter) {
            case 0:
                if (page == 0) {
                    labelKey = "item.raftcraft.scrap_hook";
                    grid[1] = new ItemStack(ModItems.IRON_NAIL);
                    grid[2] = new ItemStack(ModItems.IRON_NAIL);
                    grid[4] = new ItemStack(ModItems.VINE_ROPE);
                    grid[6] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.SCRAP_HOOK);
                } else {
                    labelKey = "block.raftcraft.collection_net";
                    grid[0] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[1] = new ItemStack(ModItems.VINE_ROPE);
                    grid[2] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[3] = new ItemStack(ModItems.VINE_ROPE);
                    grid[4] = new ItemStack(ModItems.VINE_ROPE);
                    grid[5] = new ItemStack(ModItems.VINE_ROPE);
                    grid[6] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[7] = new ItemStack(ModItems.VINE_ROPE);
                    grid[8] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.COLLECTION_NET);
                }
                break;
            case 1:
                if (page == 0) {
                    labelKey = "block.raftcraft.water_purifier";
                    grid[1] = new ItemStack(Items.GLASS_BOTTLE);
                    grid[3] = new ItemStack(ModItems.PLASTIC_SCRAP);
                    grid[4] = new ItemStack(ModItems.IRON_NAIL);
                    grid[5] = new ItemStack(ModItems.PLASTIC_SCRAP);
                    grid[6] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[7] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[8] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.WATER_PURIFIER);
                } else if (page == 1) {
                    labelKey = "block.raftcraft.grill";
                    grid[0] = new ItemStack(ModItems.IRON_NAIL);
                    grid[1] = new ItemStack(ModItems.IRON_NAIL);
                    grid[2] = new ItemStack(ModItems.IRON_NAIL);
                    grid[3] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[5] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[6] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[8] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.GRILL);
                } else {
                    labelKey = "block.raftcraft.planter_box";
                    grid[0] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[2] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[3] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[4] = new ItemStack(ModItems.PALM_LEAF);
                    grid[5] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[6] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[7] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[8] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.PLANTER_BOX);
                }
                break;
            case 2:
                if (page == 0) {
                    labelKey = "block.raftcraft.reinforced_raft_plank";
                    grid[1] = new ItemStack(ModItems.IRON_NAIL);
                    grid[3] = new ItemStack(ModItems.IRON_NAIL);
                    grid[4] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[5] = new ItemStack(ModItems.IRON_NAIL);
                    grid[7] = new ItemStack(ModItems.IRON_NAIL);
                    output = new ItemStack(ModItems.REINFORCED_RAFT_PLANK);
                } else {
                    labelKey = "item.raftcraft.iron_spear";
                    grid[1] = new ItemStack(ModItems.IRON_NAIL);
                    grid[2] = new ItemStack(Items.IRON_INGOT);
                    grid[4] = new ItemStack(Items.STICK);
                    grid[5] = new ItemStack(ModItems.IRON_NAIL);
                    grid[6] = new ItemStack(Items.STICK);
                    output = new ItemStack(ModItems.IRON_SPEAR);
                }
                break;
            default:
                if (page == 0) {
                    labelKey = "item.raftcraft.signal_compass";
                    grid[1] = new ItemStack(ModItems.BLUEPRINT_FRAGMENT);
                    grid[3] = new ItemStack(ModItems.IRON_NAIL);
                    grid[4] = new ItemStack(Items.IRON_INGOT);
                    grid[5] = new ItemStack(ModItems.IRON_NAIL);
                    grid[7] = new ItemStack(ModItems.PLASTIC_SCRAP);
                    output = new ItemStack(ModItems.SIGNAL_COMPASS);
                } else if (page == 1) {
                    labelKey = "block.raftcraft.anchor";
                    grid[1] = new ItemStack(ModItems.VINE_ROPE);
                    grid[3] = new ItemStack(ModItems.IRON_NAIL);
                    grid[4] = new ItemStack(Items.IRON_INGOT);
                    grid[5] = new ItemStack(ModItems.IRON_NAIL);
                    grid[6] = new ItemStack(Items.IRON_INGOT);
                    grid[7] = new ItemStack(Items.IRON_INGOT);
                    grid[8] = new ItemStack(Items.IRON_INGOT);
                    output = new ItemStack(ModItems.ANCHOR);
                } else {
                    labelKey = "block.raftcraft.sail";
                    grid[0] = new ItemStack(ModItems.PALM_LEAF);
                    grid[1] = new ItemStack(ModItems.PALM_LEAF);
                    grid[2] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[3] = new ItemStack(ModItems.PALM_LEAF);
                    grid[4] = new ItemStack(ModItems.PALM_LEAF);
                    grid[5] = new ItemStack(ModItems.RAFT_PLANK);
                    grid[6] = new ItemStack(ModItems.VINE_ROPE);
                    grid[7] = new ItemStack(ModItems.VINE_ROPE);
                    grid[8] = new ItemStack(ModItems.RAFT_PLANK);
                    output = new ItemStack(ModItems.SAIL);
                }
                break;
        }

        this.font.draw(graphics, new TranslationTextComponent(labelKey), rx, ry, 0x4A260D);
        AbstractGui.fill(graphics, rx, ry + 11, rx + 96, ry + 12, 0xFFB89B6A);

        int gridX = rx + 18;
        int gridY = ry + 20;
        ItemStack hovered = ItemStack.EMPTY;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int sx = gridX + col * 20;
                int sy = gridY + row * 20;
                AbstractGui.fill(graphics, sx - 1, sy - 1, sx + 17, sy + 17, 0xFF8B7355);
                AbstractGui.fill(graphics, sx, sy, sx + 16, sy + 16, 0xFFCCB894);
                ItemStack stack = grid[row * 3 + col];
                if (!stack.isEmpty()) {
                    this.itemRenderer.renderAndDecorateFakeItem(stack, sx, sy);
                    if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                        hovered = stack;
                    }
                }
            }
        }

        int outX = gridX + 20;
        int outY = gridY + 72;
        this.font.draw(graphics, new StringTextComponent("=>"), gridX + 2, outY + 4, 0x4A260D);
        AbstractGui.fill(graphics, outX - 2, outY - 2, outX + 18, outY + 18, 0xFF6B4720);
        AbstractGui.fill(graphics, outX - 1, outY - 1, outX + 17, outY + 17, 0xFFE6D4AE);
        this.itemRenderer.renderAndDecorateFakeItem(output, outX, outY);
        if (mouseX >= outX && mouseX < outX + 16 && mouseY >= outY && mouseY < outY + 16) {
            hovered = output;
        }

        String pgText = (page + 1) + "/" + getRecipeCount(currentChapter);
        AbstractGui.drawCenteredString(graphics, this.font, pgText, rx + 48, ry + 142, 0xFFEEDDBB);

        if (!hovered.isEmpty()) {
            this.renderTooltip(graphics, hovered, mouseX, mouseY);
        }
    }
}
