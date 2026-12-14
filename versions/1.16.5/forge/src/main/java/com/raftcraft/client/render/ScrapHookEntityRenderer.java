package com.raftcraft.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.raftcraft.Constants;
import com.raftcraft.entity.ScrapHookEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;

/**
 * Renders the ScrapHook projectile and a rope line connecting the player's hand to the hook.
 */
public class ScrapHookEntityRenderer extends EntityRenderer<ScrapHookEntity> {
    private static final ResourceLocation TEXTURE = Constants.id("textures/entity/scrap_hook.png");

    public ScrapHookEntityRenderer(EntityRendererManager ctx) {
        super(ctx);
    }

    @Override
    public void render(ScrapHookEntity entity, float entityYaw, float partialTick, MatrixStack poseStack, IRenderTypeBuffer bufferSource, int packedLight) {
        poseStack.pushPose();

        poseStack.pushPose();
        poseStack.scale(0.5f, 0.5f, 0.5f);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        MatrixStack.Entry entry = poseStack.last();
        IVertexBuilder vc = bufferSource.getBuffer(RenderType.entityCutout(TEXTURE));
        vertex(vc, entry, packedLight, -0.5f, -0.5f, 0, 1);
        vertex(vc, entry, packedLight, 0.5f, -0.5f, 1, 1);
        vertex(vc, entry, packedLight, 0.5f, 0.5f, 1, 0);
        vertex(vc, entry, packedLight, -0.5f, 0.5f, 0, 0);
        poseStack.popPose();

        if (entity.getOwner() instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) entity.getOwner();
            Vector3d handPos = getHandPos(player, partialTick);
            double hx = MathHelper.lerp(partialTick, entity.xo, entity.getX());
            double hy = MathHelper.lerp(partialTick, entity.yo, entity.getY()) + 0.12;
            double hz = MathHelper.lerp(partialTick, entity.zo, entity.getZ());

            float dx = (float) (handPos.x - hx);
            float dy = (float) (handPos.y - hy);
            float dz = (float) (handPos.z - hz);

            IVertexBuilder lineVc = bufferSource.getBuffer(RenderType.lines());
            MatrixStack.Entry lineEntry = poseStack.last();
            int steps = 16;
            for (int i = 0; i < steps; i++) {
                float t0 = (float) i / steps;
                float t1 = (float) (i + 1) / steps;
                float sag0 = entity.isReeling() ? 0.0f : -MathHelper.sin(t0 * (float) Math.PI) * 0.25f;
                float sag1 = entity.isReeling() ? 0.0f : -MathHelper.sin(t1 * (float) Math.PI) * 0.25f;
                lineVc.vertex(lineEntry.pose(), dx * t0, dy * t0 + sag0, dz * t0)
                        .color(196, 168, 120, 255)
                        .endVertex();
                lineVc.vertex(lineEntry.pose(), dx * t1, dy * t1 + sag1, dz * t1)
                        .color(196, 168, 120, 255)
                        .endVertex();
            }
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private Vector3d getHandPos(PlayerEntity player, float partialTick) {
        int armOffset = player.getMainArm() == HandSide.RIGHT ? 1 : -1;
        ItemStack main = player.getMainHandItem();
        if (main.getItem() != ModItems.SCRAP_HOOK) {
            armOffset = -armOffset;
        }
        Minecraft client = Minecraft.getInstance();
        if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && player == client.player) {
            Vector3d offset = new Vector3d(armOffset * 0.36, -0.18, 0.45);
            offset = offset.xRot(-MathHelper.lerp(partialTick, player.xRotO, player.xRot) * 0.017453292f);
            offset = offset.yRot(-MathHelper.lerp(partialTick, player.yRotO, player.yRot) * 0.017453292f);
            return player.getEyePosition(partialTick).add(offset);
        }
        float bodyYaw = MathHelper.lerp(partialTick, player.yBodyRotO, player.yBodyRot) * 0.017453292f;
        double sin = MathHelper.sin(bodyYaw);
        double cos = MathHelper.cos(bodyYaw);
        double px = MathHelper.lerp(partialTick, player.xo, player.getX()) - cos * armOffset * 0.35 - sin * 0.5;
        double py = MathHelper.lerp(partialTick, player.yo, player.getY()) + player.getEyeHeight() - 0.35;
        double pz = MathHelper.lerp(partialTick, player.zo, player.getZ()) - sin * armOffset * 0.35 + cos * 0.5;
        return new Vector3d(px, py, pz);
    }

    private static void vertex(IVertexBuilder vc, MatrixStack.Entry entry, int light, float x, float y, float u, float v) {
        vc.vertex(entry.pose(), x, y, 0.0f)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(entry.normal(), 0, 1, 0)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ScrapHookEntity entity) {
        return TEXTURE;
    }
}
