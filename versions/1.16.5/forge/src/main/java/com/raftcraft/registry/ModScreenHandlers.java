package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.platform.Services;
import com.raftcraft.screen.CollectionNetScreenHandler;
import com.raftcraft.screen.GrillScreenHandler;
import com.raftcraft.screen.WaterPurifierScreenHandler;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.util.ResourceLocation;

import java.util.function.BiConsumer;

public final class ModScreenHandlers {
    public static ContainerType<CollectionNetScreenHandler> COLLECTION_NET;
    public static ContainerType<WaterPurifierScreenHandler> WATER_PURIFIER;
    public static ContainerType<GrillScreenHandler> GRILL;

    private ModScreenHandlers() {}

    public static void register(BiConsumer<ResourceLocation, ContainerType<?>> registrar) {
        COLLECTION_NET = reg(registrar, "collection_net",
                Services.PLATFORM.createMenuType(CollectionNetScreenHandler::new));
        WATER_PURIFIER = reg(registrar, "water_purifier",
                Services.PLATFORM.createMenuType(WaterPurifierScreenHandler::new));
        GRILL = reg(registrar, "grill",
                Services.PLATFORM.createMenuType(GrillScreenHandler::new));
    }

    private static <T extends Container> ContainerType<T> reg(
            BiConsumer<ResourceLocation, ContainerType<?>> registrar, String name, ContainerType<T> type) {
        type.setRegistryName(Constants.id(name));
        registrar.accept(Constants.id(name), type);
        return type;
    }
}
