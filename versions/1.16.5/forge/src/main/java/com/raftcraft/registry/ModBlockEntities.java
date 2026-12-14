package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.block.entity.CollectionNetBlockEntity;
import com.raftcraft.block.entity.GrillBlockEntity;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import com.raftcraft.block.entity.WaterPurifierBlockEntity;
import com.raftcraft.platform.Services;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.ResourceLocation;

import java.util.function.BiConsumer;

public final class ModBlockEntities {
    public static TileEntityType<CollectionNetBlockEntity> COLLECTION_NET;
    public static TileEntityType<WaterPurifierBlockEntity> WATER_PURIFIER;
    public static TileEntityType<GrillBlockEntity> GRILL;
    public static TileEntityType<PlanterBoxBlockEntity> PLANTER_BOX;

    private ModBlockEntities() {}

    public static void register(BiConsumer<ResourceLocation, TileEntityType<?>> registrar) {
        COLLECTION_NET = reg(registrar, "collection_net",
                Services.PLATFORM.createBlockEntityType(CollectionNetBlockEntity::new, ModBlocks.COLLECTION_NET));
        WATER_PURIFIER = reg(registrar, "water_purifier",
                Services.PLATFORM.createBlockEntityType(WaterPurifierBlockEntity::new, ModBlocks.WATER_PURIFIER));
        GRILL = reg(registrar, "grill",
                Services.PLATFORM.createBlockEntityType(GrillBlockEntity::new, ModBlocks.GRILL));
        PLANTER_BOX = reg(registrar, "planter_box",
                Services.PLATFORM.createBlockEntityType(PlanterBoxBlockEntity::new, ModBlocks.PLANTER_BOX));
    }

    private static <T extends TileEntity> TileEntityType<T> reg(
            BiConsumer<ResourceLocation, TileEntityType<?>> registrar, String name, TileEntityType<T> type) {
        type.setRegistryName(Constants.id(name));
        registrar.accept(Constants.id(name), type);
        return type;
    }
}
