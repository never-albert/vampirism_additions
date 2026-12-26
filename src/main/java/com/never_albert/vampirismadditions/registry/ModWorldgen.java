package com.never_albert.vampirismadditions.registry;

import com.mojang.serialization.Codec;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.world.VelmorraDensityFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModWorldgen {
    public static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
        DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, VampirismAdditions.MOD_ID);

    public static final RegistryObject<Codec<? extends DensityFunction>> VELMORRA =
        DENSITY_FUNCTIONS.register("velmorra", VelmorraDensityFunction.CODEC::codec);

    public static void register(IEventBus modEventBus) {
        DENSITY_FUNCTIONS.register(modEventBus);
    }
}
