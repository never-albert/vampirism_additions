package com.never_albert.vampirismadditions.entity.dracula;

public interface IDraculaAnimations {
    enum Animation {
        NONE,
        NEEDLE_1,
        NEEDLE_2,
        FLYING_SWORD_1,
        FLYING_SWORD_2,
        ATTACK_1,
        ATTACK_2,
        BLOOD_SIPHON;

        public static Animation byOrdinal(int ordinal) {
            Animation[] values = values();
            return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : NONE;
        }
    }
}
