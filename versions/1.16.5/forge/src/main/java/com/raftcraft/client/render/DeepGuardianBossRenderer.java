package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.raftcraft.Constants;
import com.raftcraft.entity.DeepGuardianBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.util.ResourceLocation;

public class DeepGuardianBossRenderer extends MobRenderer<DeepGuardianBossEntity, BipedModel<DeepGuardianBossEntity>> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/deep_guardian_boss.png");

    public DeepGuardianBossRenderer(EntityRendererManager context) {
        super(context, new BipedModel<>(0.0f), 0.9f);
    }

    @Override
    protected void scale(DeepGuardianBossEntity entity, MatrixStack poseStack, float partialTickTime) {
        poseStack.scale(1.55f, 1.55f, 1.55f);
    }

    @Override
    public ResourceLocation getTextureLocation(DeepGuardianBossEntity entity) {
        return TEXTURE;
    }
}
