package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModFluids {
    public static final ResourceLocation BLOOD_STILL_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "block/blood_still");
    public static final ResourceLocation BLOOD_FLOW_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "block/blood_flow");

    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, VampirismAdditions.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(BuiltInRegistries.FLUID, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> BLOOD_TYPE = FLUID_TYPES.register("blood",
        () -> new FluidType(FluidType.Properties.create()
            .density(1300)
            .viscosity(1800)
            .temperature(309)
            .motionScale(0.008D)
            .canExtinguish(true)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, FlowingFluid> BLOOD = FLUIDS.register("blood",
        () -> new BaseFlowingFluid.Source(ModFluids.BLOOD_PROPERTIES));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_BLOOD = FLUIDS.register("flowing_blood",
        () -> new BaseFlowingFluid.Flowing(ModFluids.BLOOD_PROPERTIES));

    public static final BaseFlowingFluid.Properties BLOOD_PROPERTIES = new BaseFlowingFluid.Properties(
        BLOOD_TYPE, BLOOD, FLOWING_BLOOD)
        .bucket(() -> de.teamlapen.vampirism.core.ModItems.BLOOD_BUCKET.get())
        .block(ModBlocks.BLOOD)
        .explosionResistance(100.0F)
        .tickRate(9);

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
    }
}
