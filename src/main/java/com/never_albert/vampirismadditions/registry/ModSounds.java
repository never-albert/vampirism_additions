package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
        DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, VampirismAdditions.MOD_ID);

    public static final RegistryObject<SoundEvent> DRACULA_AMBIENT = register("entity.dracula.ambient");
    public static final RegistryObject<SoundEvent> DRACULA_HURT = register("entity.dracula.hurt");
    public static final RegistryObject<SoundEvent> DRACULA_DEATH = register("entity.dracula.death");
    public static final RegistryObject<SoundEvent> DRACULA_SIPHON = register("entity.dracula.siphon");
    public static final RegistryObject<SoundEvent> DRACULA_TELEPORT = register("entity.dracula.teleport");
    public static final RegistryObject<SoundEvent> DRACULA_TRANSFORM = register("entity.dracula.transform");
    public static final RegistryObject<SoundEvent> DRACULA_TRANSFORM_END = register("entity.dracula.transform_end");
    public static final RegistryObject<SoundEvent> BAT_SWARM = register("fx.bat_swarm");
    public static final RegistryObject<SoundEvent> BLOOD_PROJECTILE_HIT = register("fx.blood_projectile_hit");

    private static RegistryObject<SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
