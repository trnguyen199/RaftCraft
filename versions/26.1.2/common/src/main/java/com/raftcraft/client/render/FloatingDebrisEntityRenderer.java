package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.raftcraft.Constants;
import com.raftcraft.entity.FloatingDebrisEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class FloatingDebrisEntityRenderer extends EntityRenderer<FloatingDebrisEntity, FloatingDebrisRenderState> {
    public static final ModelLayerLocation MODEL_LAYER = new ModelLayerLocation(Constants.id("floating_debris"), "main");

    private static final Identifier[] TEXTURES = {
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
    public FloatingDebrisRenderState createRenderState() {
        return new FloatingDebrisRenderState();
    }

    @Override
    public void extractRenderState(FloatingDebrisEntity entity, FloatingDebrisRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.variant = entity.getVariant();
        state.bobPhase = entity.getBobPhase();
        state.smoothYaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    public void submit(FloatingDebrisRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraState) {
        poseStack.pushPose();
        float time = state.ageInTicks * 0.1f + state.bobPhase;
        float bob = Mth.sin(time) * 0.06f;
        float tilt = Mth.cos(time * 0.8f) * 3.5f;

        poseStack.translate(0.0, bob + 0.05, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.smoothYaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(tilt));
        if (state.variant == FloatingDebrisEntity.VARIANT_DRIFTWOOD) {
            poseStack.scale(1.1f, 0.35f, 0.7f);
        } else if (state.variant == FloatingDebrisEntity.VARIANT_PLASTIC) {
            poseStack.scale(0.85f, 0.5f, 0.85f);
        }

        int idx = Math.max(0, Math.min(TEXTURES.length - 1, state.variant));
        submitNodeCollector.submitModel(
                this.model,
                state,
                poseStack,
                RenderTypes.entityCutout(TEXTURES[idx]),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor,
                null
        );
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, cameraState);
    }
}
