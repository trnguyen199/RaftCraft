package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.platform.Services;
import com.raftcraft.screen.CollectionNetScreenHandler;
import com.raftcraft.screen.GrillScreenHandler;
import com.raftcraft.screen.WaterPurifierScreenHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.BiConsumer;

public final class ModScreenHandlers {
    public static MenuType<CollectionNetScreenHandler> COLLECTION_NET;
    public static MenuType<WaterPurifierScreenHandler> WATER_PURIFIER;
    public static MenuType<GrillScreenHandler> GRILL;

    private ModScreenHandlers() {}

    public static void register(BiConsumer<ResourceLocation, MenuType<?>> registrar) {
        COLLECTION_NET = reg(registrar, "collection_net",
                Services.PLATFORM.createMenuType(CollectionNetScreenHandler::new));
        WATER_PURIFIER = reg(registrar, "water_purifier",
                Services.PLATFORM.createMenuType(WaterPurifierScreenHandler::new));
        GRILL = reg(registrar, "grill",
                Services.PLATFORM.createMenuType(GrillScreenHandler::new));
    }

    private static <T extends AbstractContainerMenu> MenuType<T> reg(
            BiConsumer<ResourceLocation, MenuType<?>> registrar, String name, MenuType<T> type) {
        registrar.accept(Constants.id(name), type);
        return type;
    }
}
