package com.never_albert.vampirismadditions.entity.dracula;

import java.util.Locale;

public enum FightStage {
    NONE,
    PHASE_1,
    PHASE_2,
    PHASE_3;

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static FightStage byOrdinal(int ordinal) {
        FightStage[] values = values();
        return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : NONE;
    }
}
