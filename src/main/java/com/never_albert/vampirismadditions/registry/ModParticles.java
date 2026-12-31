package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
        DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, VampirismAdditions.MOD_ID);

    public static final RegistryObject<SimpleParticleType> HERITAGE_GLYPH =
        PARTICLE_TYPES.register("heritage_glyph", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> SANGUINARE =
        PARTICLE_TYPES.register("sanguinare", () -> new SimpleParticleType(false));

    private ModParticles() {}

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
