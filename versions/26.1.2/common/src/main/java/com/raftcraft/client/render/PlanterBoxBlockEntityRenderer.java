package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.raftcraft.Constants;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Renders genuine multi-texel 3D voxel geometry for all crops inside PlanterBoxBlock.
 */
public class PlanterBoxBlockEntityRenderer implements BlockEntityRenderer<PlanterBoxBlockEntity, PlanterBoxRenderState> {
    public static final ModelLayerLocation MODEL_LAYER = new ModelLayerLocation(Constants.id("planter_crops"), "main");
    private static final Identifier TEXTURE = Constants.id("textures/entity/planter_crops.png");

    private final ModelPart root;
    private final ModelPart barkSeg;
    private final ModelPart coconutFruit;
    private final ModelPart palmFrond;
    private final ModelPart melonFruit;
    private final ModelPart melonStem;
    private final ModelPart vineStem;
    private final ModelPart leafPad;
    private final ModelPart wheatGold;
    private final ModelPart wheatGreen;
    private final ModelPart potatoBush;
    private final ModelPart blossom;

    public PlanterBoxBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.root = ctx.bakeLayer(MODEL_LAYER);
        this.barkSeg = root.getChild("bark");
        this.coconutFruit = root.getChild("coconut");
        this.palmFrond = root.getChild("frond");
        this.melonFruit = root.getChild("melon");
        this.melonStem = root.getChild("melon_stem");
        this.vineStem = root.getChild("vine");
        this.leafPad = root.getChild("leaf_pad");
        this.wheatGold = root.getChild("wheat_gold");
        this.wheatGreen = root.getChild("wheat_green");
        this.potatoBush = root.getChild("potato_bush");
        this.blossom = root.getChild("blossom");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition data = new MeshDefinition();
        PartDefinition root = data.getRoot();

        root.addOrReplaceChild("melon",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, 0.0f, -4.0f, 8.0f, 7.0f, 8.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("melon_stem",
                CubeListBuilder.create().texOffs(34, 0).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 2.0f, 2.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("vine",
                CubeListBuilder.create().texOffs(34, 6).addBox(-3.0f, 0.0f, -1.0f, 6.0f, 1.0f, 2.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("leaf_pad",
                CubeListBuilder.create().texOffs(34, 11).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 1.0f, 5.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("bark",
                CubeListBuilder.create().texOffs(0, 18).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 6.0f, 4.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("coconut",
                CubeListBuilder.create().texOffs(18, 18).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 4.0f, 4.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("frond",
                CubeListBuilder.create().texOffs(0, 30).addBox(0.0f, -0.5f, -2.0f, 10.0f, 1.0f, 4.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("wheat_gold",
                CubeListBuilder.create().texOffs(30, 30).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("wheat_green",
                CubeListBuilder.create().texOffs(44, 30).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("potato_bush",
                CubeListBuilder.create().texOffs(0, 42).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 5.0f, 5.0f),
                PartPose.ZERO);
        root.addOrReplaceChild("blossom",
                CubeListBuilder.create().texOffs(22, 42).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 2.0f, 2.0f),
                PartPose.ZERO);

        return LayerDefinition.create(data, 64, 64);
    }

    @Override
    public PlanterBoxRenderState createRenderState() {
        return new PlanterBoxRenderState();
    }

    @Override
    public void extractRenderState(PlanterBoxBlockEntity entity, PlanterBoxRenderState state, float partialTick, Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, cameraPos, crumblingOverlay);
        state.cropType = entity.getCropType();
        state.growthStage = entity.getGrowthStage();
    }

    @Override
    public void submit(PlanterBoxRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        int crop = state.cropType;
        if (crop == PlanterBoxBlockEntity.CROP_NONE) return;
        int stage = Math.max(0, Math.min(3, state.growthStage));
        int light = state.lightCoords;
        int overlay = OverlayTexture.NO_OVERLAY;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.625, 0.5);

        switch (crop) {
            case PlanterBoxBlockEntity.CROP_COCONUT -> renderCoconutPalm(poseStack, collector, light, overlay, stage);
            case PlanterBoxBlockEntity.CROP_MELON -> renderMelonVine(poseStack, collector, light, overlay, stage);
            case PlanterBoxBlockEntity.CROP_POTATO -> renderPotatoBush(poseStack, collector, light, overlay, stage);
            case PlanterBoxBlockEntity.CROP_WHEAT -> renderWheatPatch(poseStack, collector, light, overlay, stage);
        }

        poseStack.popPose();
    }

    private void renderCoconutPalm(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int stage) {
        if (stage == 0) {
            drawPart(poseStack, collector, coconutFruit, light, overlay, 0.0, 0.0, 0.0, 0.9f, 0.85f, 0.9f, 15f, 0f);
            drawPart(poseStack, collector, vineStem, light, overlay, 0.0, 0.20, 0.0, 0.4f, 1.8f, 0.4f, 0f, 75f);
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
            drawPart(poseStack, collector, barkSeg, light, overlay, curX, curY, 0.0,
                    trunkScaleXZ, (segH + 0.5f) / 6.0f, trunkScaleXZ, 0f, tilt);
            curY += segH * 0.95 / 16.0;
            curX += (stage >= 2 ? 0.03 * i : 0.0);
        }

        double crownY = curY;
        float frondScale = stage == 1 ? 0.55f : (stage == 2 ? 0.82f : 1.05f);
        drawPart(poseStack, collector, leafPad, light, overlay, curX, crownY, 0.0, 0.75f, 1.3f, 0.75f, 45f, 0f);
        for (int dir = 0; dir < 4; dir++) {
            poseStack.pushPose();
            poseStack.translate(curX, crownY + 0.06, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(dir * 90.0f + (stage * 15.0f)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-22.0f));
            poseStack.scale(frondScale, 1.0f, 0.85f);
            collector.submitModelPart(palmFrond, poseStack, RenderTypes.entityCutout(TEXTURE), light, overlay, null);
            poseStack.popPose();

            if (stage >= 2) {
                poseStack.pushPose();
                poseStack.translate(curX, crownY + 0.02, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(dir * 90.0f + (stage * 15.0f)));
                poseStack.translate((10.0 * frondScale) / 16.0 * 0.82, -0.14, 0.0);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-54.0f));
                poseStack.scale(frondScale * 0.55f, 0.9f, 0.70f);
                collector.submitModelPart(palmFrond, poseStack, RenderTypes.entityCutout(TEXTURE), light, overlay, null);
                poseStack.popPose();
            }
        }

        if (stage >= 3) {
            double[][] offsets = {{0.11, -0.12, 0.08}, {-0.11, -0.13, 0.07}, {0.0, -0.12, -0.12}};
            for (double[] off : offsets) {
                drawPart(poseStack, collector, coconutFruit, light, overlay, curX + off[0], crownY + off[1], off[2],
                        0.72f, 0.78f, 0.72f, 20f, 0f);
            }
        }
    }

    private void renderMelonVine(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int stage) {
        drawPart(poseStack, collector, vineStem, light, overlay, -0.08, 0.0, -0.05, 1.1f, 1.0f, 1.0f, 20f, 0f);
        drawPart(poseStack, collector, leafPad, light, overlay, -0.16, 0.02, -0.14, 0.75f + stage * 0.10f, 1.0f, 0.75f + stage * 0.10f, 18f, 8f);
        if (stage >= 1) {
            drawPart(poseStack, collector, vineStem, light, overlay, 0.04, 0.0, -0.12, 0.9f, 1.0f, 0.9f, -35f, 0f);
            drawPart(poseStack, collector, leafPad, light, overlay, -0.18, 0.04, 0.12, 0.75f, 1.0f, 0.75f, -40f, -10f);
            drawPart(poseStack, collector, leafPad, light, overlay, 0.16, 0.03, -0.18, 0.70f, 1.0f, 0.70f, 55f, 6f);
        }
        if (stage >= 2) {
            float mScale = stage == 2 ? 0.56f : 0.80f;
            drawPart(poseStack, collector, melonFruit, light, overlay, 0.10, 0.0, 0.08, mScale, mScale * 0.95f, mScale, 12f, 0f);
            double stemY = (7.0 * mScale * 0.95) / 16.0;
            drawPart(poseStack, collector, melonStem, light, overlay, 0.10, stemY, 0.08, 0.85f, 1.0f, 0.85f, 25f, 12f);
        }
    }

    private void renderPotatoBush(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int stage) {
        float scaleXZ = 0.55f + stage * 0.14f;
        float scaleY = 0.45f + stage * 0.25f;
        double[][] clusters = {{-0.14, -0.14}, {0.14, -0.12}, {-0.12, 0.14}, {0.15, 0.15}};
        for (int i = 0; i < clusters.length; i++) {
            double cx = clusters[i][0];
            double cz = clusters[i][1];
            drawPart(poseStack, collector, potatoBush, light, overlay, cx, 0.0, cz, scaleXZ, scaleY, scaleXZ, i * 22f, 0f);
            if (stage >= 3 && i % 2 == 0) {
                drawPart(poseStack, collector, blossom, light, overlay, cx, (5.0 * scaleY) / 16.0, cz, 0.85f, 0.75f, 0.85f, 15f, 0f);
            }
        }
    }

    private void renderWheatPatch(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int stage) {
        ModelPart stalk = stage >= 2 ? wheatGold : wheatGreen;
        float hScale = (3.5f + stage * 2.5f) / 8.0f;
        for (int ix = -1; ix <= 1; ix++) {
            for (int iz = -1; iz <= 1; iz++) {
                double sx = ix * 0.16;
                double sz = iz * 0.16;
                float tilt = ((ix + iz) % 2 == 0) ? 5.0f : -5.0f;
                drawPart(poseStack, collector, stalk, light, overlay, sx, 0.0, sz, 0.65f, hScale, 0.65f, ix * 18f, tilt);
            }
        }
    }

    private static void drawPart(PoseStack poseStack, SubmitNodeCollector collector, ModelPart part, int light, int overlay,
                                 double x, double y, double z, float sx, float sy, float sz, float rotY, float rotZ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        if (rotY != 0f) poseStack.mulPose(Axis.YP.rotationDegrees(rotY));
        if (rotZ != 0f) poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ));
        poseStack.scale(sx, sy, sz);
        collector.submitModelPart(part, poseStack, RenderTypes.entityCutout(TEXTURE), light, overlay, null);
        poseStack.popPose();
    }
}
