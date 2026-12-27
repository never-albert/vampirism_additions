package com.never_albert.vampirismadditions.capability;

import javax.annotation.Nullable;
import java.util.Locale;

public enum WingStyle {
    DRACULA(1, "dracula", "Dracula (Vampirism 26.x)", false, false, "textures/entity/dracula_wings_classic.png"),
    GOTHIC(2, "gothic", "Gothic Vampire (3D)", false, false, "textures/entity/dracula_wings.png"),
    BAT(3, "bat", "Wings: Bat", true, false, "textures/entity/wings/bat_wings.png"),
    EVIL(4, "evil", "Wings: Evil", true, false, "textures/entity/wings/evil_wings.png"),
    DRAGON(5, "dragon", "Wings: Dragon", true, false, "textures/entity/wings/dragon_wings.png"),
    ANGEL(6, "angel", "Wings: Angel", true, false, "textures/entity/wings/angel_wings.png"),
    FIRE(7, "fire", "Wings: Fire", true, false, "textures/entity/wings/fire_wings.png"),
    PARROT(8, "parrot", "Wings: Parrot", true, false, "textures/entity/wings/parrot_wings.png"),
    SLIME(9, "slime", "Wings: Slime", true, false, "textures/entity/wings/slime_wings.png"),
    FAIRY(10, "fairy", "Wings: Fairy", true, true, "textures/entity/wings/fairy_wings.png"),
    MONARCH(11, "monarch", "Wings: Monarch Butterfly", true, true, "textures/entity/wings/monarch_butterfly_wings.png"),
    BLUE_BUTTERFLY(12, "blue_butterfly", "Wings: Blue Butterfly", true, true, "textures/entity/wings/blue_butterfly_wings.png");

    private final int id;
    private final String key;
    private final String displayName;
    private final boolean wingsReborn;
    private final boolean insectoid;
    private final String texturePath;

    WingStyle(int id, String key, String displayName, boolean wingsReborn, boolean insectoid, String texturePath) {
        this.id = id;
        this.key = key;
        this.displayName = displayName;
        this.wingsReborn = wingsReborn;
        this.insectoid = insectoid;
        this.texturePath = texturePath;
    }

    public int getId() {
        return id;
    }

    public String getKey() {
        return key;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isWingsReborn() {
        return wingsReborn;
    }

    public boolean isInsectoid() {
        return insectoid;
    }

    public String getTexturePath() {
        return texturePath;
    }

    public static WingStyle byOrdinal(int ordinal) {
        WingStyle[] vals = values();
        if (ordinal < 0 || ordinal >= vals.length) return GOTHIC;
        return vals[ordinal];
    }

    @Nullable
    public static WingStyle parse(String input) {
        if (input == null || input.isEmpty()) return null;
        String norm = input.trim().toLowerCase(Locale.ROOT);
        try {
            int num = Integer.parseInt(norm);
            for (WingStyle style : values()) {
                if (style.id == num) return style;
            }
            return null;
        } catch (NumberFormatException ignored) {
        }
        for (WingStyle style : values()) {
            if (style.key.equals(norm)) return style;
        }
        return null;
    }
}
