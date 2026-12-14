package com.raftcraft.block.entity;

import com.raftcraft.block.PlanterBoxBlock;
import com.raftcraft.registry.ModBlockEntities;
import com.raftcraft.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import javax.annotation.Nullable;

/**
 * Tracks planted crop type and growth progress inside a PlanterBoxBlock.
 */
public class PlanterBoxBlockEntity extends TileEntity implements ITickableTileEntity {
    public static final int CROP_NONE = 0;
    public static final int CROP_COCONUT = 1;
    public static final int CROP_MELON = 2;
    public static final int CROP_POTATO = 3;
    public static final int CROP_WHEAT = 4;

    private int cropType = CROP_NONE;
    private int growthStage = 0;
    private int growthTicks = 0;
    private static final int TICKS_PER_STAGE = 600;

    public PlanterBoxBlockEntity() {
        super(ModBlockEntities.PLANTER_BOX);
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
        switch (cropType) {
            case CROP_COCONUT: return new ItemStack(ModItems.COCONUT);
            case CROP_MELON: return new ItemStack(Items.MELON_SEEDS);
            case CROP_POTATO: return new ItemStack(Items.POTATO);
            case CROP_WHEAT: return new ItemStack(Items.WHEAT_SEEDS);
            default: return ItemStack.EMPTY;
        }
    }

    public void plant(int crop, World level, BlockPos pos) {
        this.cropType = crop;
        this.growthStage = 0;
        this.growthTicks = 0;
        syncState(level, pos);
    }

    public void boostGrowth(World level, BlockPos pos) {
        if (cropType != CROP_NONE && growthStage < 3) {
            growthStage++;
            growthTicks = 0;
            syncState(level, pos);
        }
    }

    public void harvest(World level, BlockPos pos, PlayerEntity player) {
        if (cropType == CROP_NONE || growthStage < 3) return;
        switch (cropType) {
            case CROP_COCONUT:
                giveOrDrop(player, level, pos, new ItemStack(ModItems.COCONUT, 2 + level.random.nextInt(2)));
                giveOrDrop(player, level, pos, new ItemStack(ModItems.PALM_LEAF, 2 + level.random.nextInt(2)));
                growthStage = 1;
                break;
            case CROP_MELON:
                giveOrDrop(player, level, pos, new ItemStack(Items.MELON_SLICE, 3 + level.random.nextInt(3)));
                growthStage = 1;
                break;
            case CROP_POTATO:
                giveOrDrop(player, level, pos, new ItemStack(Items.POTATO, 2 + level.random.nextInt(3)));
                cropType = CROP_NONE;
                growthStage = 0;
                break;
            case CROP_WHEAT:
                giveOrDrop(player, level, pos, new ItemStack(Items.WHEAT, 2));
                giveOrDrop(player, level, pos, new ItemStack(Items.WHEAT_SEEDS, 1 + level.random.nextInt(2)));
                cropType = CROP_NONE;
                growthStage = 0;
                break;
            default:
                break;
        }
        growthTicks = 0;
        level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundCategory.BLOCKS, 0.8f, 1.1f);
        syncState(level, pos);
    }

    private static void giveOrDrop(PlayerEntity player, World level, BlockPos pos, ItemStack stack) {
        if (!player.inventory.add(stack.copy())) {
            Block.popResource(level, pos.above(), stack);
        }
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.cropType == CROP_NONE || this.growthStage >= 3) return;
        int rate = this.level.isRainingAt(this.worldPosition.above()) ? 2 : 1;
        this.growthTicks += rate;
        if (this.growthTicks >= TICKS_PER_STAGE) {
            this.growthTicks = 0;
            this.growthStage++;
            this.syncState(this.level, this.worldPosition);
        }
    }

    private void syncState(World level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() instanceof PlanterBoxBlock) {
            level.setBlock(pos, current.setValue(PlanterBoxBlock.STAGE, growthStage), 3);
        }
        setChanged();
        level.sendBlockUpdated(pos, current, level.getBlockState(pos), 3);
    }

    @Override
    public @Nullable SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        if (this.level != null) {
            load(this.level.getBlockState(this.worldPosition), pkt.getTag());
        }
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putInt("CropType", cropType);
        tag.putInt("GrowthStage", growthStage);
        tag.putInt("GrowthTicks", growthTicks);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        cropType = tag.getInt("CropType");
        growthStage = tag.getInt("GrowthStage");
        growthTicks = tag.getInt("GrowthTicks");
    }
}
