package com.raftcraft.client;

import com.raftcraft.client.screen.SurvivalGuideScreen;
import com.raftcraft.client.test.ShowcaseTestRunner;
import com.raftcraft.item.SurvivalGuideItem;
import com.raftcraft.platform.Services;
import com.raftcraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Shared client-side helpers across Fabric, NeoForge, and Forge.
 */
public final class RaftCraftClientCommon {
    private RaftCraftClientCommon() {}

    public static void initClient() {
        SurvivalGuideItem.clientOpenGuide = () ->
                Minecraft.getInstance().setScreen(new SurvivalGuideScreen());

        if (ShowcaseTestRunner.isEnabled()) {
            ShowcaseTestRunner.init();
        }
    }

    public static float getSignalCompassAngle(ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
        if (entity == null || !ClientWorldState.hasIsland()) return 0.0f;
        BlockPos target = ClientWorldState.getIslandCenter();
        double dx = (target.getX() + 0.5) - entity.getX();
        double dz = (target.getZ() + 0.5) - entity.getZ();
        double targetYaw = Math.atan2(dz, dx) - Math.PI / 2.0;
        double entityYaw = Math.toRadians(entity.getYRot());
        double diff = Mth.wrapDegrees(Math.toDegrees(targetYaw - entityYaw)) / 360.0;
        return (float) (diff - Math.floor(diff));
    }

    public static void registerItemProperties() {
        Services.PLATFORM.registerCompassAnglePredicate(ModItems.SIGNAL_COMPASS);
    }

    public static void onClientTick(Minecraft client) {
        if (!client.isPaused() && client.level != null && client.player != null) {
            Level level = client.level;
            if (client.player.getY() > 58 && client.player.getY() < 80) {
                for (int i = 0; i < 2; i++) {
                    double px = client.player.getX() + (level.getRandom().nextDouble() - 0.5) * 26.0;
                    double pz = client.player.getZ() + (level.getRandom().nextDouble() - 0.5) * 26.0;
                    BlockPos wp = BlockPos.containing(px, 62, pz);
                    if (level.getBlockState(wp).is(Blocks.WATER) && level.getBlockState(wp.above()).isAir()) {
                        level.addParticle(ParticleTypes.FISHING, px, 62.98, pz, 0.0, 0.015, 0.20);
                    }
                }
            }
        }

        if (ShowcaseTestRunner.isEnabled()) {
            ShowcaseTestRunner.onClientTick(client);
        }
    }

    public static void onDisconnect(Minecraft client) {
        client.execute(ClientWorldState::reset);
    }
}
