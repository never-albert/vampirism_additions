package com.never_albert.vampirismadditions.entity.dracula;

public enum DraculaState {
    DEFAULT("default", FightStage.PHASE_1),
    PASSIVE("passive", FightStage.PHASE_1),
    TRANSFORMING_TO_RANGED("transform_to_ranged", FightStage.PHASE_2, true, 5 * 20),
    RANGED("ranged", FightStage.PHASE_2),
    TRANSFORMING_TO_RAGED("transforming_to_raged", FightStage.PHASE_3, true, 5 * 20),
    RAGED("raged", FightStage.PHASE_3),
    MIST("mist", FightStage.PHASE_3);

    public final String name;
    public final FightStage stage;
    public final boolean isTransforming;
    public final int transformTime;

    DraculaState(String name, FightStage stage, boolean isTransforming, int transformTime) {
        this.name = name;
        this.stage = stage;
        this.isTransforming = isTransforming;
        this.transformTime = transformTime;
    }

    DraculaState(String name, FightStage stage) {
        this(name, stage, false, 0);
    }

    public static DraculaState byOrdinal(int ordinal) {
        DraculaState[] values = values();
        return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : DEFAULT;
    }

    public static DraculaState byName(String name) {
        for (DraculaState s : values()) {
            if (s.name.equalsIgnoreCase(name) || s.name().equalsIgnoreCase(name)) {
                return s;
            }
        }
        return DEFAULT;
    }
}
