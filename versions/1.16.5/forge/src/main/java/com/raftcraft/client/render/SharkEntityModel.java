package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;

/**
 * Detailed, sculpted 3D Great White Shark model.
 */
public class SharkEntityModel extends EntityModel<SharkEntity> {
    private final ModelRenderer body;
    private final ModelRenderer midBody;
    private final ModelRenderer tail;
    private final ModelRenderer tailFin;
    private final ModelRenderer jaw;
    private final ModelRenderer leftFin;
    private final ModelRenderer rightFin;

    public SharkEntityModel() {
        this.texWidth = 128;
        this.texHeight = 128;

        this.body = new ModelRenderer(this, 0, 0);
        this.body.setPos(0.0f, 17.5f, 0.0f);
        this.body.addBox(-5.5f, -4.5f, -5.0f, 11.0f, 9.0f, 14.0f);
        this.body.texOffs(52, 0).addBox(-5.0f, -4.2f, -10.0f, 10.0f, 8.0f, 5.0f);
        this.body.texOffs(84, 0).addBox(-4.5f, -4.0f, -16.0f, 9.0f, 6.0f, 6.0f);
        this.body.texOffs(0, 24).addBox(-3.5f, -3.5f, -21.0f, 7.0f, 4.0f, 5.0f);
        this.body.texOffs(98, 14).addBox(-2.5f, -3.0f, -24.0f, 5.0f, 2.0f, 3.0f);
        this.body.texOffs(84, 14).addBox(-4.9f, -4.4f, -15.5f, 2.0f, 1.0f, 4.0f);
        this.body.texOffs(84, 14).addBox(2.9f, -4.4f, -15.5f, 2.0f, 1.0f, 4.0f);
        this.body.texOffs(58, 72).addBox(-3.0f, -1.2f, -16.5f, 6.0f, 3.0f, 7.0f);
        this.body.texOffs(58, 60).addBox(-3.0f, 0.3f, -20.0f, 6.0f, 2.0f, 7.0f);

        ModelRenderer dorsal = new ModelRenderer(this, 0, 40);
        dorsal.setPos(0.0f, -4.0f, -1.0f);
        dorsal.xRot = -0.22f;
        dorsal.addBox(-1.0f, -6.0f, -2.5f, 2.0f, 6.0f, 6.0f);
        this.body.addChild(dorsal);

        ModelRenderer dorsalMid = new ModelRenderer(this, 18, 40);
        dorsalMid.setPos(0.0f, -5.5f, 0.4f);
        dorsalMid.xRot = -0.18f;
        dorsalMid.addBox(-1.0f, -4.0f, -1.5f, 2.0f, 4.0f, 4.0f);
        dorsal.addChild(dorsalMid);

        ModelRenderer dorsalTip = new ModelRenderer(this, 32, 40);
        dorsalTip.setPos(0.0f, -3.5f, 0.6f);
        dorsalTip.xRot = -0.20f;
        dorsalTip.addBox(-0.5f, -3.0f, -0.8f, 1.0f, 3.0f, 3.0f);
        dorsalMid.addChild(dorsalTip);

        this.leftFin = new ModelRenderer(this, 52, 40);
        this.leftFin.setPos(5.0f, 2.2f, -4.5f);
        this.leftFin.xRot = 0.06f;
        this.leftFin.yRot = -0.32f;
        this.leftFin.zRot = 0.28f;
        this.leftFin.addBox(0.0f, -0.5f, -2.5f, 6.0f, 2.0f, 6.0f);
        this.body.addChild(this.leftFin);

        ModelRenderer leftFinTip = new ModelRenderer(this, 78, 40);
        leftFinTip.setPos(5.5f, -0.2f, 0.3f);
        leftFinTip.xRot = 0.04f;
        leftFinTip.yRot = -0.20f;
        leftFinTip.zRot = 0.14f;
        leftFinTip.addBox(0.0f, 0.0f, -1.5f, 6.0f, 1.0f, 4.0f);
        this.leftFin.addChild(leftFinTip);

        this.rightFin = new ModelRenderer(this, 52, 50);
        this.rightFin.setPos(-5.0f, 2.2f, -4.5f);
        this.rightFin.xRot = 0.06f;
        this.rightFin.yRot = 0.32f;
        this.rightFin.zRot = -0.28f;
        this.rightFin.addBox(-6.0f, -0.5f, -2.5f, 6.0f, 2.0f, 6.0f);
        this.body.addChild(this.rightFin);

        ModelRenderer rightFinTip = new ModelRenderer(this, 78, 50);
        rightFinTip.setPos(-5.5f, -0.2f, 0.3f);
        rightFinTip.xRot = 0.04f;
        rightFinTip.yRot = 0.20f;
        rightFinTip.zRot = -0.14f;
        rightFinTip.addBox(-6.0f, 0.0f, -1.5f, 6.0f, 1.0f, 4.0f);
        this.rightFin.addChild(rightFinTip);

        this.jaw = new ModelRenderer(this, 88, 24);
        this.jaw.setPos(0.0f, 1.8f, -9.5f);
        this.jaw.addBox(-3.5f, 0.0f, -9.0f, 7.0f, 3.0f, 9.0f);
        this.jaw.texOffs(86, 60).addBox(-3.0f, -1.3f, -8.5f, 6.0f, 2.0f, 7.0f);
        this.body.addChild(this.jaw);

        this.midBody = new ModelRenderer(this, 26, 24);
        this.midBody.setPos(0.0f, 0.0f, 8.5f);
        this.midBody.addBox(-4.0f, -3.5f, 0.0f, 8.0f, 7.0f, 8.0f);
        this.body.addChild(this.midBody);

        ModelRenderer pelvicLeft = new ModelRenderer(this, 40, 60);
        pelvicLeft.setPos(3.5f, 2.5f, 4.0f);
        pelvicLeft.yRot = -0.35f;
        pelvicLeft.zRot = 0.35f;
        pelvicLeft.addBox(0.0f, 0.0f, -1.0f, 5.0f, 1.0f, 3.0f);
        this.midBody.addChild(pelvicLeft);

        ModelRenderer pelvicRight = new ModelRenderer(this, 40, 60);
        pelvicRight.setPos(-3.5f, 2.5f, 4.0f);
        pelvicRight.yRot = 0.35f;
        pelvicRight.zRot = -0.35f;
        pelvicRight.addBox(-5.0f, 0.0f, -1.0f, 5.0f, 1.0f, 3.0f);
        this.midBody.addChild(pelvicRight);

        ModelRenderer rearDorsal = new ModelRenderer(this, 42, 40);
        rearDorsal.setPos(0.0f, -3.2f, 5.5f);
        rearDorsal.xRot = -0.45f;
        rearDorsal.addBox(-0.5f, -3.0f, -1.0f, 1.0f, 3.0f, 3.0f);
        this.midBody.addChild(rearDorsal);

        this.tail = new ModelRenderer(this, 60, 24);
        this.tail.setPos(0.0f, 0.0f, 7.5f);
        this.tail.addBox(-2.5f, -2.5f, 0.0f, 5.0f, 5.0f, 8.0f);
        this.midBody.addChild(this.tail);

        this.tailFin = new ModelRenderer(this, 0, 0);
        this.tailFin.setPos(0.0f, 0.0f, 7.5f);
        this.tail.addChild(this.tailFin);

        ModelRenderer caudalUpper = new ModelRenderer(this, 0, 60);
        caudalUpper.setPos(0.0f, 0.5f, 0.5f);
        caudalUpper.xRot = -0.38f;
        caudalUpper.addBox(-1.0f, -10.5f, -0.5f, 2.0f, 11.0f, 5.0f);
        this.tailFin.addChild(caudalUpper);

        ModelRenderer caudalTip = new ModelRenderer(this, 16, 60);
        caudalTip.setPos(0.0f, -9.8f, 1.0f);
        caudalTip.xRot = -0.24f;
        caudalTip.addBox(-0.5f, -5.5f, -0.5f, 1.0f, 6.0f, 3.0f);
        caudalUpper.addChild(caudalTip);

        ModelRenderer caudalLower = new ModelRenderer(this, 26, 60);
        caudalLower.setPos(0.0f, 0.0f, 0.2f);
        caudalLower.xRot = 0.48f;
        caudalLower.addBox(-1.0f, -0.5f, -0.5f, 2.0f, 8.0f, 4.0f);
        this.tailFin.addChild(caudalLower);
    }

    @Override
    public void setupAnim(SharkEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        int state = entity.getAiState();
        boolean aggressive = (state == SharkEntity.STATE_CHARGING_RAFT
                || state == SharkEntity.STATE_BITING_RAFT
                || state == SharkEntity.STATE_CHASING_PLAYER);

        float swimSpeed = aggressive ? 0.24f : 0.14f;
        float swayAmp = aggressive ? 0.22f : 0.13f;
        float phase = ageInTicks * swimSpeed;

        this.body.yRot = 0.0f;
        this.body.zRot = MathHelper.sin(phase * 0.5f) * 0.03f;
        this.midBody.yRot = MathHelper.sin(phase - 0.55f) * (swayAmp * 0.60f);
        this.tail.yRot = MathHelper.sin(phase - 1.15f) * swayAmp;
        this.tailFin.yRot = MathHelper.sin(phase - 1.85f) * (swayAmp * 1.45f);

        float finTilt = MathHelper.sin(phase * 0.5f) * 0.04f;
        this.leftFin.zRot = 0.28f + finTilt;
        this.rightFin.zRot = -0.28f - finTilt;

        int bite = entity.getBiteAnim();
        if (bite > 0) {
            this.jaw.xRot = MathHelper.sin((bite / 18.0f) * (float) Math.PI) * 0.78f;
        } else if (aggressive) {
            this.jaw.xRot = 0.28f + MathHelper.sin(ageInTicks * 0.25f) * 0.07f;
        } else {
            this.jaw.xRot = 0.10f + MathHelper.sin(ageInTicks * 0.10f) * 0.03f;
        }
    }

    @Override
    public void renderToBuffer(MatrixStack poseStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.body.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
