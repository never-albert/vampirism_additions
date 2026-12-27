package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

public class ModFluids {
    public static final ResourceLocation BLOOD_STILL_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "block/blood_still");
    public static final ResourceLocation BLOOD_FLOW_TEX =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "block/blood_flow");

    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, VampirismAdditions.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(ForgeRegistries.FLUIDS, VampirismAdditions.MOD_ID);

    public static final RegistryObject<FluidType> BLOOD_TYPE = FLUID_TYPES.register("blood",
        () -> new FluidType(FluidType.Properties.create()
            .density(1300)
            .viscosity(1800)
            .temperature(309)
            .motionScale(0.008D)
            .canExtinguish(true)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override
                    public ResourceLocation getStillTexture() {
                        return BLOOD_STILL_TEX;
                    }

                    @Override
                    public ResourceLocation getFlowingTexture() {
                        return BLOOD_FLOW_TEX;
                    }
                });
            }
        });

    public static final RegistryObject<FlowingFluid> BLOOD = FLUIDS.register("blood",
        () -> new ForgeFlowingFluid.Source(ModFluids.BLOOD_PROPERTIES));
    public static final RegistryObject<FlowingFluid> FLOWING_BLOOD = FLUIDS.register("flowing_blood",
        () -> new ForgeFlowingFluid.Flowing(ModFluids.BLOOD_PROPERTIES));

    public static final ForgeFlowingFluid.Properties BLOOD_PROPERTIES = new ForgeFlowingFluid.Properties(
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
