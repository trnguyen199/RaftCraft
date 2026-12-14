package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.raftcraft.Constants;
import com.raftcraft.entity.FloatingDebrisEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;

public class FloatingDebrisEntityRenderer extends EntityRenderer<FloatingDebrisEntity> {
    private static final ResourceLocation[] TEXTURES = {
            Constants.id("textures/entity/debris_crate.png"),
            Constants.id("textures/entity/debris_barrel.png"),
            Constants.id("textures/entity/debris_driftwood.png"),
            Constants.id("textures/entity/debris_plastic.png"),
            Constants.id("textures/entity/debris_supply.png")
    };

    private final FloatingDebrisEntityModel model = new FloatingDebrisEntityModel();

    public FloatingDebrisEntityRenderer(EntityRendererManager ctx) {
        super(ctx);
    }

    @Override
    public void render(FloatingDebrisEntity entity, float entityYaw, float partialTick, MatrixStack poseStack, IRenderTypeBuffer bufferSource, int packedLight) {
        poseStack.pushPose();
        float time = (entity.tickCount + partialTick) * 0.1f + entity.getBobPhase();
        float bob = MathHelper.sin(time) * 0.06f;
        float tilt = MathHelper.cos(time * 0.8f) * 3.5f;

        poseStack.translate(0.0, bob + 0.05, 0.0);
        float smoothYaw = MathHelper.rotLerp(partialTick, entity.yRotO, entity.yRot);
        poseStack.mulPose(Vector3f.YP.rotationDegrees(-smoothYaw));
        poseStack.mulPose(Vector3f.ZP.rotationDegrees(tilt));
        if (entity.getVariant() == FloatingDebrisEntity.VARIANT_DRIFTWOOD) {
            poseStack.scale(1.1f, 0.35f, 0.7f);
        } else if (entity.getVariant() == FloatingDebrisEntity.VARIANT_PLASTIC) {
            poseStack.scale(0.85f, 0.5f, 0.85f);
        }

        IVertexBuilder vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));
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
