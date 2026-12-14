package com.raftcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.raftcraft.Constants;
import com.raftcraft.entity.ScrapHookEntity;
import com.raftcraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Renders the ScrapHook projectile and a rope line connecting the player's hand to the hook.
 */
public class ScrapHookEntityRenderer extends EntityRenderer<ScrapHookEntity, ScrapHookRenderState> {
    private static final Identifier TEXTURE = Constants.id("textures/entity/scrap_hook.png");

    public ScrapHookEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ScrapHookRenderState createRenderState() {
        return new ScrapHookRenderState();
    }

    @Override
    protected boolean affectedByCulling(ScrapHookEntity entity) {
        return false;
    }

    @Override
    public void extractRenderState(ScrapHookEntity entity, ScrapHookRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (entity.getOwner() instanceof Player player) {
            Vec3 handPos = getHandPos(player, partialTick);
            double hx = Mth.lerp(partialTick, entity.xo, entity.getX());
            double hy = Mth.lerp(partialTick, entity.yo, entity.getY()) + 0.12;
            double hz = Mth.lerp(partialTick, entity.zo, entity.getZ());

            state.hasOwner = true;
            state.reeling = entity.isReeling();
            state.lineDx = (float) (handPos.x - hx);
            state.lineDy = (float) (handPos.y - hy);
            state.lineDz = (float) (handPos.z - hz);
        } else {
            state.hasOwner = false;
        }
    }

    @Override
    public void submit(ScrapHookRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraState) {
        poseStack.pushPose();

        poseStack.pushPose();
        poseStack.scale(0.5f, 0.5f, 0.5f);
        poseStack.mulPose(cameraState.orientation);
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (entry, vc) -> {
            vertex(vc, entry, state.lightCoords, -0.5f, -0.5f, 0, 1);
            vertex(vc, entry, state.lightCoords, 0.5f, -0.5f, 1, 1);
            vertex(vc, entry, state.lightCoords, 0.5f, 0.5f, 1, 0);
            vertex(vc, entry, state.lightCoords, -0.5f, 0.5f, 0, 0);
        });
        poseStack.popPose();

        if (state.hasOwner) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.lines(), (lineEntry, lineVc) -> {
                int steps = 16;
                for (int i = 0; i < steps; i++) {
                    float t0 = (float) i / steps;
                    float sag0 = state.reeling ? 0.0f : -Mth.sin(t0 * (float) Math.PI) * 0.25f;
                    float t1 = (float) (i + 1) / steps;
                    float sag1 = state.reeling ? 0.0f : -Mth.sin(t1 * (float) Math.PI) * 0.25f;
                    float dx = state.lineDx * (t1 - t0);
                    float dy = state.lineDy * (t1 - t0) + (sag1 - sag0);
                    float dz = state.lineDz * (t1 - t0);
                    float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
                    float nx = len > 1e-5f ? dx / len : 0.0f;
                    float ny = len > 1e-5f ? dy / len : 1.0f;
                    float nz = len > 1e-5f ? dz / len : 0.0f;
                    lineVc.addVertex(lineEntry, state.lineDx * t0, state.lineDy * t0 + sag0, state.lineDz * t0)
                            .setColor(196, 168, 120, 255)
                            .setNormal(lineEntry, nx, ny, nz)
                            .setLineWidth(2.0f);
                    lineVc.addVertex(lineEntry, state.lineDx * t1, state.lineDy * t1 + sag1, state.lineDz * t1)
                            .setColor(196, 168, 120, 255)
                            .setNormal(lineEntry, nx, ny, nz)
                            .setLineWidth(2.0f);
                }
            });
        }

        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, cameraState);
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
        vc.addVertex(entry, x, y, 0.0f)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(entry, 0.0f, 1.0f, 0.0f);
    }
}
