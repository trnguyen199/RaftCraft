package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.raftcraft.Constants;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SharkEntityRenderer extends MobRenderer<SharkEntity, SharkEntityModel> {
    public static final ModelLayerLocation MODEL_LAYER = new ModelLayerLocation(Constants.id("shark"), "main");
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/shark.png");

    public SharkEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new SharkEntityModel(context.bakeLayer(MODEL_LAYER)), 0.8f);
    }

    @Override
    protected void scale(SharkEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(1.25f, 1.25f, 1.25f);
    }

    @Override
    public ResourceLocation getTextureLocation(SharkEntity entity) {
        return TEXTURE;
    }
}
