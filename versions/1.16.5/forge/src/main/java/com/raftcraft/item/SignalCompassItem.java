package com.raftcraft.item;


import net.minecraft.util.text.TranslationTextComponent;
import com.raftcraft.world.RaftWorldState;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

import java.util.List;

/**
 * Signal Compass pointing straight toward the current active island spawned after sleeping.
 */
public class SignalCompassItem extends Item {
    public SignalCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity user, Hand hand) {
        if (!level.isClientSide && level instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) level;
            RaftWorldState state = RaftWorldState.get(sw);
            BlockPos center = state.getLastIslandCenter();
            if (center == null) {
                user.displayClientMessage(new TranslationTextComponent("message.raftcraft.compass_no_island"), true);
            } else {
                double dx = center.getX() - user.getX();
                double dz = center.getZ() - user.getZ();
                int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                String dir = cardinalDirection(dx, dz);
                user.displayClientMessage(new TranslationTextComponent("message.raftcraft.compass_bearing", dist, dir), true);
            }
        }
        return ActionResult.sidedSuccess(user.getItemInHand(hand), level.isClientSide());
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

    @Override
    public void appendHoverText(ItemStack stack, World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.raftcraft.signal_compass").withStyle(TextFormatting.GOLD));
    }
}
