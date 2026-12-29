package com.never_albert.vampirismadditions.util;

/**
 * Duck interface implemented via mixin on Vampirism's PotionTableBlockEntity.BrewingCapabilities
 * to track the Ultimate Brewer Hunter skill for Sovereign Blood extended potion brewing.
 */
public interface IUltimateBrewingCapabilities {
    boolean vampirismAdditions$hasUltimateBrewing();

    void vampirismAdditions$setUltimateBrewing(boolean value);
}
