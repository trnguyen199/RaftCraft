package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raftcraft.Constants;
import com.raftcraft.entity.DeepGuardianBossEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DeepGuardianBossRenderer extends MobRenderer<DeepGuardianBossEntity, HumanoidModel<DeepGuardianBossEntity>> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/deep_guardian_boss.png");

    public DeepGuardianBossRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.DROWNED)), 0.9f);
    }

    @Override
    protected void scale(DeepGuardianBossEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(1.55f, 1.55f, 1.55f);
    }

    @Override
    public ResourceLocation getTextureLocation(DeepGuardianBossEntity entity) {
        return TEXTURE;
    }
}
