package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.raftcraft.entity.FloatingDebrisEntity;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;

public class FloatingDebrisEntityModel extends EntityModel<FloatingDebrisEntity> {
    private final ModelRenderer crate;

    public FloatingDebrisEntityModel() {
        this.texWidth = 64;
        this.texHeight = 32;
        this.crate = new ModelRenderer(this, 0, 0);
        this.crate.setPos(0.0f, 0.0f, 0.0f);
        this.crate.addBox(-7.0f, 0.0f, -7.0f, 14.0f, 10.0f, 14.0f);
    }

    @Override
    public void setupAnim(FloatingDebrisEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack poseStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.crate.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
