package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.raftcraft.Constants;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

/**
 * Renders genuine multi-texel 3D voxel geometry for all crops inside PlanterBoxBlock.
 */
public class PlanterBoxBlockEntityRenderer extends TileEntityRenderer<PlanterBoxBlockEntity> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/planter_crops.png");

    private final ModelRenderer barkSeg;
    private final ModelRenderer coconutFruit;
    private final ModelRenderer palmFrond;
    private final ModelRenderer melonFruit;
    private final ModelRenderer melonStem;
    private final ModelRenderer vineStem;
    private final ModelRenderer leafPad;
    private final ModelRenderer wheatGold;
    private final ModelRenderer wheatGreen;
    private final ModelRenderer potatoBush;
    private final ModelRenderer blossom;

    public PlanterBoxBlockEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
        this.melonFruit = new ModelRenderer(64, 64, 0, 0).addBox(-4.0f, 0.0f, -4.0f, 8.0f, 7.0f, 8.0f);
        this.melonStem = new ModelRenderer(64, 64, 34, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 2.0f, 2.0f);
        this.vineStem = new ModelRenderer(64, 64, 34, 6).addBox(-3.0f, 0.0f, -1.0f, 6.0f, 1.0f, 2.0f);
        this.leafPad = new ModelRenderer(64, 64, 34, 11).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 1.0f, 5.0f);
        this.barkSeg = new ModelRenderer(64, 64, 0, 18).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 6.0f, 4.0f);
        this.coconutFruit = new ModelRenderer(64, 64, 18, 18).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 4.0f, 4.0f);
        this.palmFrond = new ModelRenderer(64, 64, 0, 30).addBox(0.0f, -0.5f, -2.0f, 10.0f, 1.0f, 4.0f);
        this.wheatGold = new ModelRenderer(64, 64, 30, 30).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f);
        this.wheatGreen = new ModelRenderer(64, 64, 44, 30).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f);
        this.potatoBush = new ModelRenderer(64, 64, 0, 42).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 5.0f, 5.0f);
        this.blossom = new ModelRenderer(64, 64, 22, 42).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 2.0f, 2.0f);
    }

    @Override
    public void render(PlanterBoxBlockEntity entity, float partialTick, MatrixStack poseStack, IRenderTypeBuffer bufferSource, int light, int overlay) {
        int crop = entity.getCropType();
        if (crop == PlanterBoxBlockEntity.CROP_NONE) return;
        int stage = Math.max(0, Math.min(3, entity.getGrowthStage()));

        IVertexBuilder vc = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));
        poseStack.pushPose();
        poseStack.translate(0.5, 0.625, 0.5);

        switch (crop) {
            case PlanterBoxBlockEntity.CROP_COCONUT:
                renderCoconutPalm(poseStack, vc, light, overlay, stage);
                break;
            case PlanterBoxBlockEntity.CROP_MELON:
                renderMelonVine(poseStack, vc, light, overlay, stage);
                break;
            case PlanterBoxBlockEntity.CROP_POTATO:
                renderPotatoBush(poseStack, vc, light, overlay, stage);
                break;
            case PlanterBoxBlockEntity.CROP_WHEAT:
                renderWheatPatch(poseStack, vc, light, overlay, stage);
                break;
            default:
                break;
        }

        poseStack.popPose();
    }

    private void renderCoconutPalm(MatrixStack poseStack, IVertexBuilder vc, int light, int overlay, int stage) {
        if (stage == 0) {
            drawPart(poseStack, vc, coconutFruit, light, overlay, 0.0, 0.0, 0.0, 0.9f, 0.85f, 0.9f, 15f, 0f);
            drawPart(poseStack, vc, vineStem, light, overlay, 0.0, 0.20, 0.0, 0.4f, 1.8f, 0.4f, 0f, 75f);
            return;
        }

        float trunkHeight = stage == 1 ? 7.0f : (stage == 2 ? 12.0f : 16.5f);
        float trunkScaleXZ = stage == 1 ? 0.58f : 0.78f;

        int segments = stage + 1;
        double curX = 0.0;
        double curY = 0.0;
        float segH = trunkHeight / segments;
        for (int i = 0; i < segments; i++) {
            float tilt = (stage >= 2) ? (i * 4.5f) : 0f;
            drawPart(poseStack, vc, barkSeg, light, overlay, curX, curY, 0.0,
                    trunkScaleXZ, (segH + 0.5f) / 6.0f, trunkScaleXZ, 0f, tilt);
            curY += segH * 0.95 / 16.0;
            curX += (stage >= 2 ? 0.03 * i : 0.0);
        }

        double crownY = curY;
        float frondScale = stage == 1 ? 0.55f : (stage == 2 ? 0.82f : 1.05f);
        drawPart(poseStack, vc, leafPad, light, overlay, curX, crownY, 0.0, 0.75f, 1.3f, 0.75f, 45f, 0f);
        for (int dir = 0; dir < 4; dir++) {
            poseStack.pushPose();
            poseStack.translate(curX, crownY + 0.06, 0.0);
            poseStack.mulPose(Vector3f.YP.rotationDegrees(dir * 90.0f + (stage * 15.0f)));
            poseStack.mulPose(Vector3f.ZP.rotationDegrees(-22.0f));
            poseStack.scale(frondScale, 1.0f, 0.85f);
            palmFrond.render(poseStack, vc, light, overlay);
            poseStack.popPose();

            if (stage >= 2) {
                poseStack.pushPose();
                poseStack.translate(curX, crownY + 0.02, 0.0);
                poseStack.mulPose(Vector3f.YP.rotationDegrees(dir * 90.0f + (stage * 15.0f)));
                poseStack.translate((10.0 * frondScale) / 16.0 * 0.82, -0.14, 0.0);
                poseStack.mulPose(Vector3f.ZP.rotationDegrees(-54.0f));
                poseStack.scale(frondScale * 0.55f, 0.9f, 0.70f);
                palmFrond.render(poseStack, vc, light, overlay);
                poseStack.popPose();
            }
        }

        if (stage >= 3) {
            double[][] offsets = {{0.11, -0.12, 0.08}, {-0.11, -0.13, 0.07}, {0.0, -0.12, -0.12}};
            for (double[] off : offsets) {
                drawPart(poseStack, vc, coconutFruit, light, overlay, curX + off[0], crownY + off[1], off[2],
                        0.72f, 0.78f, 0.72f, 20f, 0f);
            }
        }
    }

    private void renderMelonVine(MatrixStack poseStack, IVertexBuilder vc, int light, int overlay, int stage) {
        drawPart(poseStack, vc, vineStem, light, overlay, -0.08, 0.0, -0.05, 1.1f, 1.0f, 1.0f, 20f, 0f);
        drawPart(poseStack, vc, leafPad, light, overlay, -0.16, 0.02, -0.14, 0.75f + stage * 0.10f, 1.0f, 0.75f + stage * 0.10f, 18f, 8f);
        if (stage >= 1) {
            drawPart(poseStack, vc, vineStem, light, overlay, 0.04, 0.0, -0.12, 0.9f, 1.0f, 0.9f, -35f, 0f);
            drawPart(poseStack, vc, leafPad, light, overlay, -0.18, 0.04, 0.12, 0.75f, 1.0f, 0.75f, -40f, -10f);
            drawPart(poseStack, vc, leafPad, light, overlay, 0.16, 0.03, -0.18, 0.70f, 1.0f, 0.70f, 55f, 6f);
        }
        if (stage >= 2) {
            float mScale = stage == 2 ? 0.56f : 0.80f;
            drawPart(poseStack, vc, melonFruit, light, overlay, 0.10, 0.0, 0.08, mScale, mScale * 0.95f, mScale, 12f, 0f);
            double stemY = (7.0 * mScale * 0.95) / 16.0;
            drawPart(poseStack, vc, melonStem, light, overlay, 0.10, stemY, 0.08, 0.85f, 1.0f, 0.85f, 25f, 12f);
        }
    }

    private void renderPotatoBush(MatrixStack poseStack, IVertexBuilder vc, int light, int overlay, int stage) {
        float scaleXZ = 0.55f + stage * 0.14f;
        float scaleY = 0.45f + stage * 0.25f;
        double[][] clusters = {{-0.14, -0.14}, {0.14, -0.12}, {-0.12, 0.14}, {0.15, 0.15}};
        for (int i = 0; i < clusters.length; i++) {
            double cx = clusters[i][0];
            double cz = clusters[i][1];
            drawPart(poseStack, vc, potatoBush, light, overlay, cx, 0.0, cz, scaleXZ, scaleY, scaleXZ, i * 22f, 0f);
            if (stage >= 3 && i % 2 == 0) {
                drawPart(poseStack, vc, blossom, light, overlay, cx, (5.0 * scaleY) / 16.0, cz, 0.85f, 0.75f, 0.85f, 15f, 0f);
            }
        }
    }

    private void renderWheatPatch(MatrixStack poseStack, IVertexBuilder vc, int light, int overlay, int stage) {
        ModelRenderer stalk = stage >= 2 ? wheatGold : wheatGreen;
        float hScale = (3.5f + stage * 2.5f) / 8.0f;
        for (int ix = -1; ix <= 1; ix++) {
            for (int iz = -1; iz <= 1; iz++) {
                double sx = ix * 0.16;
                double sz = iz * 0.16;
                float tilt = ((ix + iz) % 2 == 0) ? 5.0f : -5.0f;
                drawPart(poseStack, vc, stalk, light, overlay, sx, 0.0, sz, 0.65f, hScale, 0.65f, ix * 18f, tilt);
            }
        }
    }

    private static void drawPart(MatrixStack poseStack, IVertexBuilder vc, ModelRenderer part, int light, int overlay,
                                 double x, double y, double z, float sx, float sy, float sz, float rotY, float rotZ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        if (rotY != 0f) poseStack.mulPose(Vector3f.YP.rotationDegrees(rotY));
        if (rotZ != 0f) poseStack.mulPose(Vector3f.ZP.rotationDegrees(rotZ));
        poseStack.scale(sx, sy, sz);
        part.render(poseStack, vc, light, overlay);
        poseStack.popPose();
    }
}
