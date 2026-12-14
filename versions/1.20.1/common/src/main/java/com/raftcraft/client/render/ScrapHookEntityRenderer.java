package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raftcraft.Constants;
import com.raftcraft.entity.ScrapHookEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Renders the ScrapHook projectile and a rope line connecting the player's hand to the hook.
 */
public class ScrapHookEntityRenderer extends EntityRenderer<ScrapHookEntity> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/scrap_hook.png");

    public ScrapHookEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ScrapHookEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();

        poseStack.pushPose();
        poseStack.scale(0.5f, 0.5f, 0.5f);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        PoseStack.Pose entry = poseStack.last();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));
        vertex(vc, entry, packedLight, -0.5f, -0.5f, 0, 1);
        vertex(vc, entry, packedLight, 0.5f, -0.5f, 1, 1);
        vertex(vc, entry, packedLight, 0.5f, 0.5f, 1, 0);
        vertex(vc, entry, packedLight, -0.5f, 0.5f, 0, 0);
        poseStack.popPose();

        if (entity.getOwner() instanceof Player player) {
            Vec3 handPos = getHandPos(player, partialTick);
            double hx = Mth.lerp(partialTick, entity.xo, entity.getX());
            double hy = Mth.lerp(partialTick, entity.yo, entity.getY()) + 0.12;
            double hz = Mth.lerp(partialTick, entity.zo, entity.getZ());

            float dx = (float) (handPos.x - hx);
            float dy = (float) (handPos.y - hy);
            float dz = (float) (handPos.z - hz);

            VertexConsumer lineVc = bufferSource.getBuffer(RenderType.lineStrip());
            PoseStack.Pose lineEntry = poseStack.last();
            int steps = 16;
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                float sag = entity.isReeling() ? 0.0f : -Mth.sin(t * (float) Math.PI) * 0.25f;
                lineVc.vertex(lineEntry.pose(), dx * t, dy * t + sag, dz * t)
                        .color(196, 168, 120, 255)
                        .normal(lineEntry.normal(), 0, 1, 0)
                        .endVertex();
            }
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private Vec3 getHandPos(Player player, float partialTick) {
        int armOffset = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        ItemStack main = player.getMainHandItem();
        if (!main.is(ModItems.SCRAP_HOOK)) {
            armOffset = -armOffset;
        }
        Minecraft client = Minecraft.getInstance();
        if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && player == client.player) {
            Vec3 offset = new Vec3(armOffset * 0.36, -0.18, 0.45);
            offset = offset.xRot(-Mth.lerp(partialTick, player.xRotO, player.getXRot()) * 0.017453292f);
            offset = offset.yRot(-Mth.lerp(partialTick, player.yRotO, player.getYRot()) * 0.017453292f);
            return player.getEyePosition(partialTick).add(offset);
        }
        float bodyYaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot) * 0.017453292f;
        double sin = Mth.sin(bodyYaw);
        double cos = Mth.cos(bodyYaw);
        double px = Mth.lerp(partialTick, player.xo, player.getX()) - cos * armOffset * 0.35 - sin * 0.5;
        double py = Mth.lerp(partialTick, player.yo, player.getY()) + player.getEyeHeight() - 0.35;
        double pz = Mth.lerp(partialTick, player.zo, player.getZ()) - sin * armOffset * 0.35 + cos * 0.5;
        return new Vec3(px, py, pz);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose entry, int light, float x, float y, float u, float v) {
        vc.vertex(entry.pose(), x, y, 0.0f)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(entry.normal(), 0.0f, 1.0f, 0.0f)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ScrapHookEntity entity) {
        return TEXTURE;
    }
}
