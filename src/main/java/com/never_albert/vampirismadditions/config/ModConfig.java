package com.never_albert.vampirismadditions.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue DRAGON_WING_SOUNDS = BUILDER
        .comment("Enable Ender Dragon flap sounds when opening, flapping, or flying with vampire wings.")
        .define("dragonWingSounds", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ModConfig() {}

    public static boolean isDragonWingSoundsEnabled() {
        return SPEC.isLoaded() && DRAGON_WING_SOUNDS.get();
    }
}
