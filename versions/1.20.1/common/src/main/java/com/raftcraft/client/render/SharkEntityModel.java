package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Detailed, sculpted 3D Great White Shark model.
 */
public class SharkEntityModel extends EntityModel<SharkEntity> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart midBody;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart jaw;
    private final ModelPart leftFin;
    private final ModelPart rightFin;

    public SharkEntityModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.midBody = this.body.getChild("mid_body");
        this.tail = this.midBody.getChild("tail");
        this.tailFin = this.tail.getChild("tail_fin");
        this.jaw = this.body.getChild("jaw");
        this.leftFin = this.body.getChild("left_fin");
        this.rightFin = this.body.getChild("right_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition root = modelData.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5f, -4.5f, -5.0f, 11.0f, 9.0f, 14.0f)
                        .texOffs(52, 0).addBox(-5.0f, -4.2f, -10.0f, 10.0f, 8.0f, 5.0f)
                        .texOffs(84, 0).addBox(-4.5f, -4.0f, -16.0f, 9.0f, 6.0f, 6.0f)
                        .texOffs(0, 24).addBox(-3.5f, -3.5f, -21.0f, 7.0f, 4.0f, 5.0f)
                        .texOffs(98, 14).addBox(-2.5f, -3.0f, -24.0f, 5.0f, 2.0f, 3.0f)
                        .texOffs(84, 14).addBox(-4.9f, -4.4f, -15.5f, 2.0f, 1.0f, 4.0f)
                        .texOffs(84, 14).addBox(2.9f, -4.4f, -15.5f, 2.0f, 1.0f, 4.0f)
                        .texOffs(58, 72).addBox(-3.0f, -1.2f, -16.5f, 6.0f, 3.0f, 7.0f)
                        .texOffs(58, 60).addBox(-3.0f, 0.3f, -20.0f, 6.0f, 2.0f, 7.0f),
                PartPose.offset(0.0f, 17.5f, 0.0f));

        PartDefinition dorsal = body.addOrReplaceChild("dorsal_fin",
                CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-1.0f, -6.0f, -2.5f, 2.0f, 6.0f, 6.0f),
                PartPose.offsetAndRotation(0.0f, -4.0f, -1.0f, -0.22f, 0.0f, 0.0f));
        PartDefinition dorsalMid = dorsal.addOrReplaceChild("dorsal_mid",
                CubeListBuilder.create()
                        .texOffs(18, 40).addBox(-1.0f, -4.0f, -1.5f, 2.0f, 4.0f, 4.0f),
                PartPose.offsetAndRotation(0.0f, -5.5f, 0.4f, -0.18f, 0.0f, 0.0f));
        dorsalMid.addOrReplaceChild("dorsal_tip",
                CubeListBuilder.create()
                        .texOffs(32, 40).addBox(-0.5f, -3.0f, -0.8f, 1.0f, 3.0f, 3.0f),
                PartPose.offsetAndRotation(0.0f, -3.5f, 0.6f, -0.20f, 0.0f, 0.0f));

        PartDefinition leftFin = body.addOrReplaceChild("left_fin",
                CubeListBuilder.create()
                        .texOffs(52, 40).addBox(0.0f, -0.5f, -2.5f, 6.0f, 2.0f, 6.0f),
                PartPose.offsetAndRotation(5.0f, 2.2f, -4.5f, 0.06f, -0.32f, 0.28f));
        leftFin.addOrReplaceChild("left_fin_tip",
                CubeListBuilder.create()
                        .texOffs(78, 40).addBox(0.0f, 0.0f, -1.5f, 6.0f, 1.0f, 4.0f),
                PartPose.offsetAndRotation(5.5f, -0.2f, 0.3f, 0.04f, -0.20f, 0.14f));

        PartDefinition rightFin = body.addOrReplaceChild("right_fin",
                CubeListBuilder.create()
                        .texOffs(52, 50).addBox(-6.0f, -0.5f, -2.5f, 6.0f, 2.0f, 6.0f),
                PartPose.offsetAndRotation(-5.0f, 2.2f, -4.5f, 0.06f, 0.32f, -0.28f));
        rightFin.addOrReplaceChild("right_fin_tip",
                CubeListBuilder.create()
                        .texOffs(78, 50).addBox(-6.0f, 0.0f, -1.5f, 6.0f, 1.0f, 4.0f),
                PartPose.offsetAndRotation(-5.5f, -0.2f, 0.3f, 0.04f, 0.20f, -0.14f));

        body.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(88, 24).addBox(-3.5f, 0.0f, -9.0f, 7.0f, 3.0f, 9.0f)
                        .texOffs(86, 60).addBox(-3.0f, -1.3f, -8.5f, 6.0f, 2.0f, 7.0f),
                PartPose.offset(0.0f, 1.8f, -9.5f));

        PartDefinition midBody = body.addOrReplaceChild("mid_body",
                CubeListBuilder.create()
                        .texOffs(26, 24).addBox(-4.0f, -3.5f, 0.0f, 8.0f, 7.0f, 8.0f),
                PartPose.offset(0.0f, 0.0f, 8.5f));

        midBody.addOrReplaceChild("pelvic_left",
                CubeListBuilder.create().texOffs(40, 60).addBox(0.0f, 0.0f, -1.0f, 5.0f, 1.0f, 3.0f),
                PartPose.offsetAndRotation(3.5f, 2.5f, 4.0f, 0.0f, -0.35f, 0.35f));
        midBody.addOrReplaceChild("pelvic_right",
                CubeListBuilder.create().texOffs(40, 60).addBox(-5.0f, 0.0f, -1.0f, 5.0f, 1.0f, 3.0f),
                PartPose.offsetAndRotation(-3.5f, 2.5f, 4.0f, 0.0f, 0.35f, -0.35f));
        midBody.addOrReplaceChild("rear_dorsal",
                CubeListBuilder.create().texOffs(42, 40).addBox(-0.5f, -3.0f, -1.0f, 1.0f, 3.0f, 3.0f),
                PartPose.offsetAndRotation(0.0f, -3.2f, 5.5f, -0.45f, 0.0f, 0.0f));

        PartDefinition tail = midBody.addOrReplaceChild("tail",
                CubeListBuilder.create()
                        .texOffs(60, 24).addBox(-2.5f, -2.5f, 0.0f, 5.0f, 5.0f, 8.0f),
                PartPose.offset(0.0f, 0.0f, 7.5f));

        PartDefinition tailFin = tail.addOrReplaceChild("tail_fin",
                CubeListBuilder.create(),
                PartPose.offset(0.0f, 0.0f, 7.5f));
        PartDefinition caudalUpper = tailFin.addOrReplaceChild("caudal_upper",
                CubeListBuilder.create().texOffs(0, 60).addBox(-1.0f, -10.5f, -0.5f, 2.0f, 11.0f, 5.0f),
                PartPose.offsetAndRotation(0.0f, 0.5f, 0.5f, -0.38f, 0.0f, 0.0f));
        caudalUpper.addOrReplaceChild("caudal_tip",
                CubeListBuilder.create().texOffs(16, 60).addBox(-0.5f, -5.5f, -0.5f, 1.0f, 6.0f, 3.0f),
                PartPose.offsetAndRotation(0.0f, -9.8f, 1.0f, -0.24f, 0.0f, 0.0f));
        tailFin.addOrReplaceChild("caudal_lower",
                CubeListBuilder.create().texOffs(26, 60).addBox(-1.0f, -0.5f, -0.5f, 2.0f, 8.0f, 4.0f),
                PartPose.offsetAndRotation(0.0f, 0.0f, 0.2f, 0.48f, 0.0f, 0.0f));

        return LayerDefinition.create(modelData, 128, 128);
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
        this.body.zRot = Mth.sin(phase * 0.5f) * 0.03f;
        this.midBody.yRot = Mth.sin(phase - 0.55f) * (swayAmp * 0.60f);
        this.tail.yRot = Mth.sin(phase - 1.15f) * swayAmp;
        this.tailFin.yRot = Mth.sin(phase - 1.85f) * (swayAmp * 1.45f);

        float finTilt = Mth.sin(phase * 0.5f) * 0.04f;
        this.leftFin.zRot = 0.28f + finTilt;
        this.rightFin.zRot = -0.28f - finTilt;

        int bite = entity.getBiteAnim();
        if (bite > 0) {
            this.jaw.xRot = Mth.sin((bite / 18.0f) * (float) Math.PI) * 0.78f;
        } else if (aggressive) {
            this.jaw.xRot = 0.28f + Mth.sin(ageInTicks * 0.25f) * 0.07f;
        } else {
            this.jaw.xRot = 0.10f + Mth.sin(ageInTicks * 0.10f) * 0.03f;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
