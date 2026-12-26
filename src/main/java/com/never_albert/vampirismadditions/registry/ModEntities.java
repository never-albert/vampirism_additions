package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.DraculaEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, VampirismAdditions.MOD_ID);

    public static final RegistryObject<EntityType<DraculaEntity>> DRACULA = ENTITIES.register("dracula",
        () -> EntityType.Builder.of(DraculaEntity::new, MobCategory.MONSTER)
            .sized(0.9F, 2.8F)
            .fireImmune()
            .build("dracula"));

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(DRACULA.get(), DraculaEntity.createAttributes().build());
    }
}
