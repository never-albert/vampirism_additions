package com.never_albert.vampirismadditions.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DRAGON_WING_SOUNDS = BUILDER
        .comment("Enable Ender Dragon flap sounds when opening, flapping, or flying with vampire wings.")
        .define("dragonWingSounds", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ModConfig() {}

    public static boolean isDragonWingSoundsEnabled() {
        return SPEC.isLoaded() && DRAGON_WING_SOUNDS.get();
    }
}
