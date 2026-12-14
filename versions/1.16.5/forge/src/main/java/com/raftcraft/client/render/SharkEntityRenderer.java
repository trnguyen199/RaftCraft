package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.raftcraft.Constants;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.util.ResourceLocation;

public class SharkEntityRenderer extends MobRenderer<SharkEntity, SharkEntityModel> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/shark.png");

    public SharkEntityRenderer(EntityRendererManager context) {
        super(context, new SharkEntityModel(), 0.8f);
    }

    @Override
    protected void scale(SharkEntity entity, MatrixStack poseStack, float partialTickTime) {
        poseStack.scale(1.25f, 1.25f, 1.25f);
    }

    @Override
    public ResourceLocation getTextureLocation(SharkEntity entity) {
        return TEXTURE;
    }
}
