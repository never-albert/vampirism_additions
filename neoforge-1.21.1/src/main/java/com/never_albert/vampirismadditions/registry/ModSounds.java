package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
        DeferredRegister.create(Registries.SOUND_EVENT, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_AMBIENT = register("entity.dracula.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_HURT = register("entity.dracula.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_DEATH = register("entity.dracula.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_SIPHON = register("entity.dracula.siphon");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_TELEPORT = register("entity.dracula.teleport");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_TRANSFORM = register("entity.dracula.transform");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRACULA_TRANSFORM_END = register("entity.dracula.transform_end");
    public static final DeferredHolder<SoundEvent, SoundEvent> BAT_SWARM = register("fx.bat_swarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOOD_PROJECTILE_HIT = register("fx.blood_projectile_hit");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
