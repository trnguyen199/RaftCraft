package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.block.entity.CollectionNetBlockEntity;
import com.raftcraft.block.entity.GrillBlockEntity;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import com.raftcraft.block.entity.WaterPurifierBlockEntity;
import com.raftcraft.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.BiConsumer;

public final class ModBlockEntities {
    public static BlockEntityType<CollectionNetBlockEntity> COLLECTION_NET;
    public static BlockEntityType<WaterPurifierBlockEntity> WATER_PURIFIER;
    public static BlockEntityType<GrillBlockEntity> GRILL;
    public static BlockEntityType<PlanterBoxBlockEntity> PLANTER_BOX;

    private ModBlockEntities() {}

    public static void register(BiConsumer<ResourceLocation, BlockEntityType<?>> registrar) {
        COLLECTION_NET = reg(registrar, "collection_net",
                Services.PLATFORM.createBlockEntityType(CollectionNetBlockEntity::new, ModBlocks.COLLECTION_NET));
        WATER_PURIFIER = reg(registrar, "water_purifier",
                Services.PLATFORM.createBlockEntityType(WaterPurifierBlockEntity::new, ModBlocks.WATER_PURIFIER));
        GRILL = reg(registrar, "grill",
                Services.PLATFORM.createBlockEntityType(GrillBlockEntity::new, ModBlocks.GRILL));
        PLANTER_BOX = reg(registrar, "planter_box",
                Services.PLATFORM.createBlockEntityType(PlanterBoxBlockEntity::new, ModBlocks.PLANTER_BOX));
    }

    private static <T extends BlockEntity> BlockEntityType<T> reg(
            BiConsumer<ResourceLocation, BlockEntityType<?>> registrar, String name, BlockEntityType<T> type) {
        registrar.accept(Constants.id(name), type);
        return type;
    }
}
