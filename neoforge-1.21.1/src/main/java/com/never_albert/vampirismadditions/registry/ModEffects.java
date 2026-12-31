package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.effect.BleedingMobEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
        DeferredRegister.create(Registries.MOB_EFFECT, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<MobEffect, BleedingMobEffect> BLEEDING =
        MOB_EFFECTS.register("bleeding", BleedingMobEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> EXPOSED =
        MOB_EFFECTS.register("exposed", () -> new SimpleMobEffect(MobEffectCategory.HARMFUL, 0x762D45));

    public static final DeferredHolder<MobEffect, MobEffect> AURA_OF_DARKNESS =
        MOB_EFFECTS.register("aura_of_darkness", () -> new SimpleMobEffect(MobEffectCategory.BENEFICIAL, 0x333333));

    public static final DeferredHolder<MobEffect, MobEffect> INQUISITOR_MARK =
        MOB_EFFECTS.register("inquisitor_mark", () -> new SimpleMobEffect(MobEffectCategory.HARMFUL, 0xE6B83A));

    public static final DeferredHolder<MobEffect, MobEffect> SUN_SENSITIVITY =
        MOB_EFFECTS.register("sun_sensitivity", () -> new SimpleMobEffect(MobEffectCategory.HARMFUL, 0xFFF2B3));

    public static void register(IEventBus modEventBus) {
        MOB_EFFECTS.register(modEventBus);
    }

    public static class SimpleMobEffect extends MobEffect {
        public SimpleMobEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
