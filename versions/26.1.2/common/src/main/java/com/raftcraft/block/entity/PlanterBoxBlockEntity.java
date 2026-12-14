package com.raftcraft.block.entity;

import com.raftcraft.block.PlanterBoxBlock;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks planted crop type and growth progress inside a PlanterBoxBlock.
 */
public class PlanterBoxBlockEntity extends BlockEntity {
    public static final int CROP_NONE = 0;
    public static final int CROP_COCONUT = 1;
    public static final int CROP_MELON = 2;
    public static final int CROP_POTATO = 3;
    public static final int CROP_WHEAT = 4;

    private int cropType = CROP_NONE;
    private int growthStage = 0;
    private int growthTicks = 0;
    private static final int TICKS_PER_STAGE = 600; // 30s per stage

    public PlanterBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLANTER_BOX, pos, state);
    }

    public int getCropType() {
        return cropType;
    }

    public int getGrowthStage() {
        return growthStage;
    }

    public static int cropFromItem(Item item) {
        if (item == ModItems.COCONUT) return CROP_COCONUT;
        if (item == Items.MELON_SEEDS) return CROP_MELON;
        if (item == Items.POTATO) return CROP_POTATO;
        if (item == Items.WHEAT_SEEDS) return CROP_WHEAT;
        return CROP_NONE;
    }

    public ItemStack getSeedStack() {
        return switch (cropType) {
            case CROP_COCONUT -> new ItemStack(ModItems.COCONUT);
            case CROP_MELON -> new ItemStack(Items.MELON_SEEDS);
            case CROP_POTATO -> new ItemStack(Items.POTATO);
            case CROP_WHEAT -> new ItemStack(Items.WHEAT_SEEDS);
            default -> ItemStack.EMPTY;
        };
    }

    public void plant(int crop, Level level, BlockPos pos) {
        this.cropType = crop;
        this.growthStage = 0;
        this.growthTicks = 0;
        syncState(level, pos);
    }

    public void boostGrowth(Level level, BlockPos pos) {
        if (cropType != CROP_NONE && growthStage < 3) {
            growthStage++;
            growthTicks = 0;
            syncState(level, pos);
        }
    }

    public void harvest(Level level, BlockPos pos, Player player) {
        if (cropType == CROP_NONE || growthStage < 3) return;
        switch (cropType) {
            case CROP_COCONUT -> {
                giveOrDrop(player, level, pos, new ItemStack(ModItems.COCONUT, 2 + level.getRandom().nextInt(2)));
                giveOrDrop(player, level, pos, new ItemStack(ModItems.PALM_LEAF, 2 + level.getRandom().nextInt(2)));
                growthStage = 1; // Re-grows coconuts!
            }
            case CROP_MELON -> {
                giveOrDrop(player, level, pos, new ItemStack(Items.MELON_SLICE, 3 + level.getRandom().nextInt(3)));
                growthStage = 1;
            }
            case CROP_POTATO -> {
                giveOrDrop(player, level, pos, new ItemStack(Items.POTATO, 2 + level.getRandom().nextInt(3)));
                cropType = CROP_NONE;
                growthStage = 0;
            }
            case CROP_WHEAT -> {
                giveOrDrop(player, level, pos, new ItemStack(Items.WHEAT, 2));
                giveOrDrop(player, level, pos, new ItemStack(Items.WHEAT_SEEDS, 1 + level.getRandom().nextInt(2)));
                cropType = CROP_NONE;
                growthStage = 0;
            }
        }
        growthTicks = 0;
        level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.8f, 1.1f);
        syncState(level, pos);
    }

    private static void giveOrDrop(Player player, Level level, BlockPos pos, ItemStack stack) {
        if (!player.getInventory().add(stack.copy())) {
            Block.popResource(level, pos.above(), stack);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, PlanterBoxBlockEntity be) {
        if (be.cropType == CROP_NONE || be.growthStage >= 3) return;
        int rate = level.isRainingAt(pos.above()) ? 2 : 1;
        be.growthTicks += rate;
        if (be.growthTicks >= TICKS_PER_STAGE) {
            be.growthTicks = 0;
            be.growthStage++;
            be.syncState(level, pos);
        }
    }

    private void syncState(Level level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() instanceof PlanterBoxBlock) {
            level.setBlock(pos, current.setValue(PlanterBoxBlock.STAGE, growthStage), Block.UPDATE_ALL);
        }
        setChanged();
        level.sendBlockUpdated(pos, current, level.getBlockState(pos), Block.UPDATE_ALL);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("CropType", cropType);
        output.putInt("GrowthStage", growthStage);
        output.putInt("GrowthTicks", growthTicks);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null && cropType != CROP_NONE) {
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, getSeedStack());
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        cropType = input.getIntOr("CropType", CROP_NONE);
        growthStage = input.getIntOr("GrowthStage", 0);
        growthTicks = input.getIntOr("GrowthTicks", 0);
    }
}
