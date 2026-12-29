package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.items.ExtendedPotionMix;
import de.teamlapen.vampirism.effects.VampirismPotion;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 Sovereign-Blood-extended Hunter potions (NeoForge 1.21.1).
 * Unlocked by the Marshall "Ultimate Brewer" skill at the Hunter Potion Table.
 */
public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
        DeferredRegister.create(Registries.POTION, VampirismAdditions.MOD_ID);

    private static final double SOVEREIGN_FACTOR = 1.6D;
    private static final int VERY_DURABLE_COUNT = 4;
    private static final int VERY_DURABLE_COUNT_EFFICIENT = 2;
    private static final int VERY_DURABLE_COUNT_EXTENDED = 8;
    private static final int VERY_DURABLE_COUNT_EFFICIENT_EXTENDED = 4;
    private static final int VERY_STRONG_COUNT = 8;
    private static final int VERY_STRONG_COUNT_EFFICIENT = 4;
    private static final int VERY_STRONG_COUNT_EXTENDED = 16;
    private static final int VERY_STRONG_COUNT_EFFICIENT_EXTENDED = 8;

    private static final int[][] ROUNDING = {
        { 1200, 1 },
        { 6000, 300 },
        { 18000, 1200 },
        { 36000, 6000 },
        { 72000, 12000 },
        { Integer.MAX_VALUE, 18000 }
    };

    private record Family(
        String name,
        Holder<MobEffect> effect,
        int base,
        int longDuration,
        int strongDuration,
        int baseAmplifier,
        int strongAmplifier,
        int amplifierStep,
        boolean instant
    ) {
        static Family of(String name, Holder<MobEffect> effect, int base, int longDuration, int strongDuration, int strongAmplifier, int amplifierStep, boolean instant) {
            return new Family(name, effect, base, longDuration, strongDuration, 0, strongAmplifier, amplifierStep, instant);
        }
    }

    private static final Family SLOW_FALLING = Family.of("slow_falling", MobEffects.SLOW_FALLING, 1800, 4800, 0, 0, 0, false);
    private static final Family LUCK = Family.of("luck", MobEffects.LUCK, 6000, 16000, 0, 0, 0, false);
    private static final Family WEAKNESS = Family.of("weakness", MobEffects.WEAKNESS, 1800, 4800, 0, 0, 0, false);
    private static final Family STRENGTH = Family.of("strength", MobEffects.DAMAGE_BOOST, 3600, 9600, 1800, 1, 1, false);
    private static final Family REGENERATION = Family.of("regeneration", MobEffects.REGENERATION, 900, 1800, 450, 1, 1, false);
    private static final Family POISON = Family.of("poison", MobEffects.POISON, 900, 1800, 432, 1, 1, false);
    private static final Family WATER_BREATHING = Family.of("water_breathing", MobEffects.WATER_BREATHING, 3600, 9600, 0, 0, 0, false);
    private static final Family SLOWNESS = Family.of("slowness", MobEffects.MOVEMENT_SLOWDOWN, 1800, 4800, 400, 3, 2, false);
    private static final Family SWIFTNESS = Family.of("swiftness", MobEffects.MOVEMENT_SPEED, 3600, 9600, 1800, 1, 1, false);
    private static final Family FIRE_RESISTANCE = Family.of("fire_resistance", MobEffects.FIRE_RESISTANCE, 3600, 9600, 0, 0, 0, false);
    private static final Family LEAPING = Family.of("leaping", MobEffects.JUMP, 3600, 9600, 1800, 1, 1, false);
    private static final Family INVISIBILITY = Family.of("invisibility", MobEffects.INVISIBILITY, 3600, 9600, 0, 0, 0, false);
    private static final Family NIGHT_VISION = Family.of("night_vision", MobEffects.NIGHT_VISION, 3600, 9600, 0, 0, 0, false);
    private static final Family HEALING = Family.of("healing", MobEffects.HEAL, 1, 0, 1, 1, 1, true);
    private static final Family NAUSEA = Family.of("nausea", MobEffects.CONFUSION, 1800, 4800, 0, 0, 0, false);
    private static final Family BLINDNESS = Family.of("blindness", MobEffects.BLINDNESS, 1800, 4800, 0, 0, 0, false);
    private static final Family HEALTH_BOOST = Family.of("health_boost", MobEffects.HEALTH_BOOST, 1800, 4800, 400, 1, 1, false);
    private static final Family WIND_CHARGED = Family.of("wind_charged", MobEffects.WIND_CHARGED, 3600, 9600, 0, 0, 0, false);
    private static final Family WEAVING = Family.of("weaving", MobEffects.WEAVING, 3600, 9600, 0, 0, 0, false);
    private static final Family OOZING = Family.of("oozing", MobEffects.OOZING, 3600, 9600, 0, 0, 0, false);
    private static final Family INFESTED = Family.of("infested", MobEffects.INFESTED, 3600, 9600, 0, 0, 0, false);

    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_SLOW_FALLING_EXTENDED = extended("very_long_slow_falling_extended", SLOW_FALLING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_LUCK = potion("very_long_luck", LUCK, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_LUCK_EXTENDED = extended("very_long_luck_extended", LUCK, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WEAKNESS_EXTENDED = extended("very_long_weakness_extended", WEAKNESS, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_STRENGTH_EXTENDED = extended("very_long_strength_extended", STRENGTH, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_STRENGTH_EXTENDED = extended("very_strong_strength_extended", STRENGTH, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_STRENGTH_EXTENDED = extended("long_strong_strength_extended", STRENGTH, 2, 1);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_REGENERATION_EXTENDED = extended("very_strong_regeneration_extended", REGENERATION, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_REGENERATION_EXTENDED = extended("very_long_regeneration_extended", REGENERATION, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_REGENERATION_EXTENDED = extended("long_strong_regeneration_extended", REGENERATION, 2, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_POISON_EXTENDED = extended("very_strong_poison_extended", POISON, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_POISON_EXTENDED = extended("long_strong_poison_extended", POISON, 2, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_POISON_EXTENDED = extended("very_long_poison_extended", POISON, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_HEALING_EXTENDED = extended("very_strong_healing_extended", HEALING, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WATER_BREATHING_EXTENDED = extended("very_long_water_breathing_extended", WATER_BREATHING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_SLOWNESS_EXTENDED = extended("very_strong_slowness_extended", SLOWNESS, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_SLOWNESS_EXTENDED = extended("very_long_slowness_extended", SLOWNESS, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_SLOWNESS_EXTENDED = extended("long_strong_slowness_extended", SLOWNESS, 2, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_SWIFTNESS_EXTENDED = extended("very_strong_swiftness_extended", SWIFTNESS, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_SWIFTNESS_EXTENDED = extended("very_long_swiftness_extended", SWIFTNESS, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_SWIFTNESS_EXTENDED = extended("long_strong_swiftness_extended", SWIFTNESS, 2, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_FIRE_RESISTANCE_EXTENDED = extended("very_long_fire_resistance_extended", FIRE_RESISTANCE, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_LEAPING_EXTENDED = extended("very_strong_leaping_extended", LEAPING, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_LEAPING_EXTENDED = extended("very_long_leaping_extended", LEAPING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_LEAPING_EXTENDED = extended("long_strong_leaping_extended", LEAPING, 2, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_INVISIBILITY_EXTENDED = extended("very_long_invisibility_extended", INVISIBILITY, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_NIGHT_VISION_EXTENDED = extended("very_long_night_vision_extended", NIGHT_VISION, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_NAUSEA_EXTENDED = extended("very_long_nausea_extended", NAUSEA, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_BLINDNESS_EXTENDED = extended("very_long_blindness_extended", BLINDNESS, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_HEALTH_BOOST_EXTENDED = extended("very_long_health_boost_extended", HEALTH_BOOST, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_STRONG_HEALTH_BOOST_EXTENDED = extended("very_strong_health_boost_extended", HEALTH_BOOST, 0, 2);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_STRONG_HEALTH_BOOST_EXTENDED = extended("long_strong_health_boost_extended", HEALTH_BOOST, 2, 2);

    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_WIND_CHARGED = potion("long_wind_charged", WIND_CHARGED, 1, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WIND_CHARGED = potion("very_long_wind_charged", WIND_CHARGED, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WIND_CHARGED_EXTENDED = extended("very_long_wind_charged_extended", WIND_CHARGED, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_WEAVING = potion("long_weaving", WEAVING, 1, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WEAVING = potion("very_long_weaving", WEAVING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_WEAVING_EXTENDED = extended("very_long_weaving_extended", WEAVING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_OOZING = potion("long_oozing", OOZING, 1, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_OOZING = potion("very_long_oozing", OOZING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_OOZING_EXTENDED = extended("very_long_oozing_extended", OOZING, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> LONG_INFESTED = potion("long_infested", INFESTED, 1, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_INFESTED = potion("very_long_infested", INFESTED, 2, 0);
    public static final DeferredHolder<Potion, VampirismPotion.HunterPotion> VERY_LONG_INFESTED_EXTENDED = extended("very_long_infested_extended", INFESTED, 2, 0);

    private static DeferredHolder<Potion, VampirismPotion.HunterPotion> potion(String name, Family family, int durableSteps, int strongSteps) {
        return register(name, family, durableSteps, strongSteps, false);
    }

    private static DeferredHolder<Potion, VampirismPotion.HunterPotion> extended(String name, Family family, int durableSteps, int strongSteps) {
        return register(name, family, durableSteps, strongSteps, true);
    }

    private static DeferredHolder<Potion, VampirismPotion.HunterPotion> register(String name, Family family, int durableSteps, int strongSteps, boolean sovereign) {
        return POTIONS.register(name, () -> new VampirismPotion.HunterPotion(
            family.name(),
            new MobEffectInstance(family.effect(), duration(family, durableSteps, strongSteps, sovereign), amplifier(family, strongSteps, sovereign))
        ));
    }

    private static int duration(Family family, int durableSteps, int strongSteps, boolean sovereign) {
        if (family.instant()) return 1;
        double duration = family.base();
        if (durableSteps > 0) duration *= Math.pow((double) family.longDuration() / family.base(), durableSteps);
        if (strongSteps > 0) duration = duration * family.strongDuration() / family.base();
        return snap(duration, sovereign ? SOVEREIGN_FACTOR : 1.0D);
    }

    private static int snap(double duration, double factor) {
        double scaled = duration * factor;
        for (int[] step : ROUNDING) {
            if (scaled < step[0]) {
                long granularity = step[1];
                return (int) Math.max(1L, (long) Math.ceil(scaled / granularity) * granularity);
            }
        }
        return Math.max(1, (int) Math.ceil(scaled));
    }

    private static int amplifier(Family family, int strongSteps, boolean sovereign) {
        int amp = strongSteps == 0 ? family.baseAmplifier()
            : strongSteps == 1 ? family.strongAmplifier()
            : family.strongAmplifier() + family.amplifierStep();
        return family.instant() && sovereign ? amp + 1 : amp;
    }

    private static boolean mixesRegistered = false;

    public static void registerPotionMixes() {
        if (mixesRegistered) return;
        mixesRegistered = true;

        veryDurableExtendedOnly(Potions.LONG_SLOW_FALLING, VERY_LONG_SLOW_FALLING_EXTENDED);
        veryDurableExtendedOnly(Potions.LONG_WEAKNESS, VERY_LONG_WEAKNESS_EXTENDED);
        veryDurableExtendedOnly(Potions.LONG_WATER_BREATHING, VERY_LONG_WATER_BREATHING_EXTENDED);
        veryDurableExtendedOnly(Potions.LONG_FIRE_RESISTANCE, VERY_LONG_FIRE_RESISTANCE_EXTENDED);
        veryDurableExtendedOnly(Potions.LONG_INVISIBILITY, VERY_LONG_INVISIBILITY_EXTENDED);
        veryDurableExtendedOnly(Potions.LONG_NIGHT_VISION, VERY_LONG_NIGHT_VISION_EXTENDED);
        veryStrongExtendedOnly(Potions.STRONG_HEALING, VERY_STRONG_HEALING_EXTENDED);

        veryDurable(de.teamlapen.vampirism.core.ModPotions.LONG_LUCK, VERY_LONG_LUCK, VERY_LONG_LUCK_EXTENDED);

        durable(Potions.WIND_CHARGED, LONG_WIND_CHARGED);
        durable(Potions.WEAVING, LONG_WEAVING);
        durable(Potions.OOZING, LONG_OOZING);
        durable(Potions.INFESTED, LONG_INFESTED);
        veryDurable(LONG_WIND_CHARGED, VERY_LONG_WIND_CHARGED, VERY_LONG_WIND_CHARGED_EXTENDED);
        veryDurable(LONG_WEAVING, VERY_LONG_WEAVING, VERY_LONG_WEAVING_EXTENDED);
        veryDurable(LONG_OOZING, VERY_LONG_OOZING, VERY_LONG_OOZING_EXTENDED);
        veryDurable(LONG_INFESTED, VERY_LONG_INFESTED, VERY_LONG_INFESTED_EXTENDED);

        extendedFamily(
            Potions.LONG_STRENGTH, Potions.STRONG_STRENGTH,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_STRENGTH, VERY_LONG_STRENGTH_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_STRENGTH, VERY_STRONG_STRENGTH_EXTENDED,
            LONG_STRONG_STRENGTH_EXTENDED
        );
        extendedFamily(
            Potions.LONG_REGENERATION, Potions.STRONG_REGENERATION,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_REGENERATION, VERY_LONG_REGENERATION_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_REGENERATION, VERY_STRONG_REGENERATION_EXTENDED,
            LONG_STRONG_REGENERATION_EXTENDED
        );
        extendedFamily(
            Potions.LONG_POISON, Potions.STRONG_POISON,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_POISON, VERY_LONG_POISON_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_POISON, VERY_STRONG_POISON_EXTENDED,
            LONG_STRONG_POISON_EXTENDED
        );
        extendedFamily(
            Potions.LONG_SLOWNESS, Potions.STRONG_SLOWNESS,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_SLOWNESS, VERY_LONG_SLOWNESS_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_SLOWNESS, VERY_STRONG_SLOWNESS_EXTENDED,
            LONG_STRONG_SLOWNESS_EXTENDED
        );
        extendedFamily(
            Potions.LONG_SWIFTNESS, Potions.STRONG_SWIFTNESS,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_SWIFTNESS, VERY_LONG_SWIFTNESS_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_SWIFTNESS, VERY_STRONG_SWIFTNESS_EXTENDED,
            LONG_STRONG_SWIFTNESS_EXTENDED
        );
        extendedFamily(
            Potions.LONG_LEAPING, Potions.STRONG_LEAPING,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_LEAPING, VERY_LONG_LEAPING_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_LEAPING, VERY_STRONG_LEAPING_EXTENDED,
            LONG_STRONG_LEAPING_EXTENDED
        );

        veryDurableExtendedOnly(de.teamlapen.vampirism.core.ModPotions.LONG_NAUSEA, VERY_LONG_NAUSEA_EXTENDED);
        veryDurableExtendedOnly(de.teamlapen.vampirism.core.ModPotions.LONG_BLINDNESS, VERY_LONG_BLINDNESS_EXTENDED);

        extendedFamily(
            de.teamlapen.vampirism.core.ModPotions.LONG_HEALTH_BOOST,
            de.teamlapen.vampirism.core.ModPotions.STRONG_HEALTH_BOOST,
            de.teamlapen.vampirism.core.ModPotions.VERY_LONG_HEALTH_BOOST, VERY_LONG_HEALTH_BOOST_EXTENDED,
            de.teamlapen.vampirism.core.ModPotions.VERY_STRONG_HEALTH_BOOST, VERY_STRONG_HEALTH_BOOST_EXTENDED,
            LONG_STRONG_HEALTH_BOOST_EXTENDED
        );
    }

    private static void extendedFamily(
        Holder<Potion> vanillaLong,
        Holder<Potion> vanillaStrong,
        Holder<Potion> longCell,
        Holder<Potion> longCellExtended,
        Holder<Potion> strongCell,
        Holder<Potion> strongCellExtended,
        Holder<Potion> capstoneExtended
    ) {
        veryDurableExtendedOnly(vanillaLong, longCellExtended);
        veryStrongExtendedOnly(vanillaStrong, strongCellExtended);
        veryStrongExtendedOnly(longCell, capstoneExtended);
        veryStrongFromExtended(longCellExtended, capstoneExtended);
        veryDurableExtendedOnly(strongCell, capstoneExtended);
        veryDurableFromExtended(strongCellExtended, capstoneExtended);
    }

    private static void durable(Holder<Potion> in, Holder<Potion> out) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, out)
                .ingredient(() -> Ingredient.of(Items.REDSTONE), 1)
                .blood()
                .build()
        );
    }

    private static void veryDurable(Holder<Potion> in, Holder<Potion> out, Holder<Potion> outExtended) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, out)
                .ingredient(() -> Ingredient.of(Items.REDSTONE_BLOCK), VERY_DURABLE_COUNT, VERY_DURABLE_COUNT_EFFICIENT)
                .blood()
                .durable()
                .build()
        );
        veryDurableExtendedOnly(in, outExtended);
    }

    private static void veryDurableExtendedOnly(Holder<Potion> in, Holder<Potion> outExtended) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, outExtended)
                .ingredient(() -> Ingredient.of(Items.REDSTONE_BLOCK), VERY_DURABLE_COUNT_EXTENDED, VERY_DURABLE_COUNT_EFFICIENT_EXTENDED)
                .extraIngredient(() -> Ingredient.of(ModItems.SOVEREIGN_BLOOD.get()), 1)
                .durable()
                .build()
        );
    }

    private static void veryDurableFromExtended(Holder<Potion> in, Holder<Potion> outExtended) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, outExtended)
                .ingredient(() -> Ingredient.of(Items.REDSTONE_BLOCK), VERY_DURABLE_COUNT, VERY_DURABLE_COUNT_EFFICIENT)
                .blood()
                .durable()
                .build()
        );
    }

    private static void veryStrongExtendedOnly(Holder<Potion> in, Holder<Potion> outExtended) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, outExtended)
                .ingredient(() -> Ingredient.of(Items.GLOWSTONE), VERY_STRONG_COUNT_EXTENDED, VERY_STRONG_COUNT_EFFICIENT_EXTENDED)
                .extraIngredient(() -> Ingredient.of(ModItems.SOVEREIGN_BLOOD.get()), 1)
                .concentrated()
                .build()
        );
    }

    private static void veryStrongFromExtended(Holder<Potion> in, Holder<Potion> outExtended) {
        VampirismAPI.extendedBrewingRecipeRegistry().addMix(
            new ExtendedPotionMix.Builder(in, outExtended)
                .ingredient(() -> Ingredient.of(Items.GLOWSTONE), VERY_STRONG_COUNT, VERY_STRONG_COUNT_EFFICIENT)
                .blood()
                .concentrated()
                .build()
        );
    }

    public static void register(IEventBus modEventBus) {
        POTIONS.register(modEventBus);
    }
}
