package com.never_albert.vampirismadditions.bloodmoon;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/**
 * Tracks client-side Blood Moon visual state and smooth fade transitions.
 */
public final class BloodMoonClientState {
    private static boolean active = false;
    private static float progress = 0.0F;
    private static float prevProgress = 0.0F;

    private BloodMoonClientState() {}

    public static void setActive(boolean value) {
        active = value;
    }

    public static boolean isActive() {
        return active;
    }

    public static void tick() {
        prevProgress = progress;
        Minecraft mc = Minecraft.getInstance();
        boolean shouldShow = active && mc.level != null && mc.level.dimension().equals(Level.OVERWORLD);
        float step = 0.025F; // ~2 seconds smooth transition
        if (shouldShow) {
            progress = Math.min(1.0F, progress + step);
        } else {
            progress = Math.max(0.0F, progress - step);
        }
    }

    public static float getProgress(float partialTick) {
        return prevProgress + (progress - prevProgress) * partialTick;
    }
}
