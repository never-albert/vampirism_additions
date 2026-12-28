package com.never_albert.vampirismadditions.skill;

/**
 * Marker interface for Vampire King skill tree skills that consume royal skill points
 * instead of regular Vampirism skill points.
 */
public interface IKingSkill {
    default boolean requiresRoyalPoint() {
        return true;
    }
}
