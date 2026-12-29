package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.blockentity.BloodAltarBlockEntity;
import com.never_albert.vampirismadditions.blockentity.InfuserBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, VampirismAdditions.MOD_ID);

    public static final RegistryObject<BlockEntityType<BloodAltarBlockEntity>> BLOOD_ALTAR =
        BLOCK_ENTITIES.register("blood_altar", () ->
            BlockEntityType.Builder.of(BloodAltarBlockEntity::new, ModBlocks.BLOOD_ALTAR.get()).build(null));

    public static final RegistryObject<BlockEntityType<InfuserBlockEntity>> BLOOD_INFUSER =
        BLOCK_ENTITIES.register("blood_infuser", () ->
            BlockEntityType.Builder.of(InfuserBlockEntity::new, ModBlocks.BLOOD_INFUSER.get()).build(null));

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
