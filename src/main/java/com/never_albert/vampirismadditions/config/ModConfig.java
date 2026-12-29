package com.never_albert.vampirismadditions.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue DRAGON_WING_SOUNDS = BUILDER
        .comment("Enable Ender Dragon flap sounds when opening, flapping, or flying with vampire wings.")
        .define("dragonWingSounds", false);

    public static final ForgeConfigSpec.IntValue VAMPIRE_LEVELUP_COOLDOWN_TICKS = BUILDER
        .comment("Cooldown in ticks between vampire Altar of Infusion level-ups starting from level 5 (default: 48000 = 2 in-game days / 40 real minutes; 0 to disable).")
        .defineInRange("vampireLevelUpCooldownTicks", 48000, 0, 1728000);

    public static final ForgeConfigSpec.IntValue VAMPIRE_BLOOD_MOON_MIN_LEVEL = BUILDER
        .comment("Minimum target vampire level that requires an active Blood Moon to perform the Altar of Infusion ritual (default: 12; 0 to disable).")
        .defineInRange("vampireBloodMoonMinLevel", 12, 0, 16);

    public static final ForgeConfigSpec.IntValue CASTLE_BARRIER_MIN_LORD_LEVEL = BUILDER
        .comment("Minimum Lord Level required to pass through the arcane progression barrier surrounding Vampire Castles (default: 5; 0 to disable).")
        .defineInRange("castleBarrierMinLordLevel", 5, 0, 6);

    public static final ForgeConfigSpec.IntValue CASTLE_BARRIER_COURTYARD_PADDING = BUILDER
        .comment("Horizontal padding in blocks around Vampire Castle structures covered by the progression barrier (courtyard and grounds, default: 14).")
        .defineInRange("castleBarrierCourtyardPadding", 14, 0, 48);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ModConfig() {}

    public static boolean isDragonWingSoundsEnabled() {
        return SPEC.isLoaded() && DRAGON_WING_SOUNDS.get();
    }

    public static int getVampireLevelUpCooldownTicks() {
        return SPEC.isLoaded() ? VAMPIRE_LEVELUP_COOLDOWN_TICKS.get() : 48000;
    }

    public static int getVampireBloodMoonMinLevel() {
        return SPEC.isLoaded() ? VAMPIRE_BLOOD_MOON_MIN_LEVEL.get() : 12;
    }

    public static int getCastleBarrierMinLordLevel() {
        return SPEC.isLoaded() ? CASTLE_BARRIER_MIN_LORD_LEVEL.get() : 5;
    }

    public static int getCastleBarrierCourtyardPadding() {
        return SPEC.isLoaded() ? CASTLE_BARRIER_COURTYARD_PADDING.get() : 14;
    }
}
