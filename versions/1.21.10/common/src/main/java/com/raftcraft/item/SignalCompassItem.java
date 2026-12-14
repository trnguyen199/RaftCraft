package com.raftcraft.item;

import com.raftcraft.world.RaftWorldState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Signal Compass pointing straight toward the current active island spawned after sleeping.
 */
public class SignalCompassItem extends Item {
    public SignalCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!level.isClientSide() && level instanceof ServerLevel sw) {
            RaftWorldState state = RaftWorldState.get(sw);
            BlockPos center = state.getLastIslandCenter();
            if (center == null) {
                user.displayClientMessage(Component.translatable("message.raftcraft.compass_no_island"), true);
            } else {
                double dx = center.getX() - user.getX();
                double dz = center.getZ() - user.getZ();
                int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                String dir = cardinalDirection(dx, dz);
                user.displayClientMessage(Component.translatable("message.raftcraft.compass_bearing", dist, dir), true);
            }
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    private static String cardinalDirection(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dz, dx));
        // 0 = East, 90 = South, 180/-180 = West, -90 = North
        if (angle >= -22.5 && angle < 22.5) return "E";
        if (angle >= 22.5 && angle < 67.5) return "SE";
        if (angle >= 67.5 && angle < 112.5) return "S";
        if (angle >= 112.5 && angle < 157.5) return "SW";
        if (angle >= 157.5 || angle < -157.5) return "W";
        if (angle >= -157.5 && angle < -112.5) return "NW";
        if (angle >= -112.5 && angle < -67.5) return "N";
        return "NE";
    }

    /**
     * 1.21.4+: client item models use the vanilla "minecraft:compass" lodestone target,
     * so the server keeps a LODESTONE_TRACKER component pointing at the active island.
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel sw, net.minecraft.world.entity.Entity entity, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.EquipmentSlot slot) {
        if (entity.tickCount % 20 != 0) return;
        BlockPos center = RaftWorldState.get(sw).getLastIslandCenter();
        net.minecraft.world.item.component.LodestoneTracker current =
                stack.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
        if (center == null) {
            if (current != null) stack.remove(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
            return;
        }
        net.minecraft.core.GlobalPos target = net.minecraft.core.GlobalPos.of(sw.dimension(), center);
        if (current == null || current.target().isEmpty() || !current.target().get().equals(target)) {
            stack.set(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER,
                    new net.minecraft.world.item.component.LodestoneTracker(java.util.Optional.of(target), false));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.raftcraft.signal_compass").withStyle(ChatFormatting.GOLD));
    }
}
