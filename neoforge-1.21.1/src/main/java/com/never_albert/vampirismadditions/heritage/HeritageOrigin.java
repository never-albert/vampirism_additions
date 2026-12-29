package com.never_albert.vampirismadditions.heritage;

import java.util.Locale;

public enum HeritageOrigin {
    INDEPENDENT,
    INHERITED;

    public static HeritageOrigin byName(String name) {
        if (name == null) return INDEPENDENT;
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return INDEPENDENT;
        }
    }
}
