package com.raftcraft.registry;

import com.raftcraft.Constants;
import com.raftcraft.entity.DeepGuardianBossEntity;
import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.entity.ScrapHookEntity;
import com.raftcraft.entity.SharkEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.util.ResourceLocation;

import java.util.function.BiConsumer;

public final class ModEntities {
    public static EntityType<FloatingDebrisEntity> FLOATING_DEBRIS;
    public static EntityType<ScrapHookEntity> SCRAP_HOOK;
    public static EntityType<SharkEntity> SHARK;
    public static EntityType<DeepGuardianBossEntity> DEEP_GUARDIAN_BOSS;

    private ModEntities() {}

    public static void register(BiConsumer<ResourceLocation, EntityType<?>> registrar) {
        FLOATING_DEBRIS = reg(registrar, "floating_debris",
                EntityType.Builder.<FloatingDebrisEntity>of(FloatingDebrisEntity::new, EntityClassification.MISC)
                        .sized(0.9f, 0.65f)
                        .clientTrackingRange(8)
                        .updateInterval(1)
                        .build("floating_debris"));

        SCRAP_HOOK = reg(registrar, "scrap_hook",
                EntityType.Builder.<ScrapHookEntity>of(ScrapHookEntity::new, EntityClassification.MISC)
                        .sized(0.35f, 0.35f)
                        .clientTrackingRange(8)
                        .updateInterval(1)
                        .build("scrap_hook"));

        SHARK = reg(registrar, "shark",
                EntityType.Builder.of(SharkEntity::new, EntityClassification.WATER_CREATURE)
                        .sized(1.6f, 0.9f)
                        .clientTrackingRange(10)
                        .updateInterval(1)
                        .build("shark"));

        DEEP_GUARDIAN_BOSS = reg(registrar, "deep_guardian_boss",
                EntityType.Builder.of(DeepGuardianBossEntity::new, EntityClassification.MONSTER)
                        .sized(1.2f, 2.8f)
                        .clientTrackingRange(10)
                        .build("deep_guardian_boss"));
    }

    public static void registerAttributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeModifierMap.MutableAttribute> registrar) {
        registrar.accept(SHARK, SharkEntity.createAttributes());
        registrar.accept(DEEP_GUARDIAN_BOSS, DeepGuardianBossEntity.createAttributes());
    }

    private static <T extends Entity> EntityType<T> reg(
            BiConsumer<ResourceLocation, EntityType<?>> registrar, String name, EntityType<T> type) {
        type.setRegistryName(Constants.id(name));
        registrar.accept(Constants.id(name), type);
        return type;
    }
}
