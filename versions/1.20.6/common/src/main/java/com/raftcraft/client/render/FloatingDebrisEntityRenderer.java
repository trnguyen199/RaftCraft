package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.raftcraft.Constants;
import com.raftcraft.entity.FloatingDebrisEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class FloatingDebrisEntityRenderer extends EntityRenderer<FloatingDebrisEntity> {
    public static final ModelLayerLocation MODEL_LAYER = new ModelLayerLocation(Constants.id("floating_debris"), "main");

    private static final ResourceLocation[] TEXTURES = {
            Constants.id("textures/entity/debris_crate.png"),
            Constants.id("textures/entity/debris_barrel.png"),
            Constants.id("textures/entity/debris_driftwood.png"),
            Constants.id("textures/entity/debris_plastic.png"),
            Constants.id("textures/entity/debris_supply.png")
    };

    private final FloatingDebrisEntityModel model;

    public FloatingDebrisEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new FloatingDebrisEntityModel(ctx.bakeLayer(MODEL_LAYER));
    }

    @Override
    public void render(FloatingDebrisEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float time = (entity.tickCount + partialTick) * 0.1f + entity.getBobPhase();
        float bob = Mth.sin(time) * 0.06f;
        float tilt = Mth.cos(time * 0.8f) * 3.5f;

        poseStack.translate(0.0, bob + 0.05, 0.0);
        float smoothYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(-smoothYaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(tilt));
        if (entity.getVariant() == FloatingDebrisEntity.VARIANT_DRIFTWOOD) {
            poseStack.scale(1.1f, 0.35f, 0.7f);
        } else if (entity.getVariant() == FloatingDebrisEntity.VARIANT_PLASTIC) {
            poseStack.scale(0.85f, 0.5f, 0.85f);
        }

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));
        this.model.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FloatingDebrisEntity entity) {
        int idx = Math.max(0, Math.min(TEXTURES.length - 1, entity.getVariant()));
        return TEXTURES[idx];
    }
}
