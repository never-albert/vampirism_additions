package com.never_albert.vampirismadditions.capability;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * Stores Vampirism 26.1.2 face editor customization (eye/fang positions and hide toggles).
 */
public class FaceCustomizationData implements INBTSerializable<CompoundTag> {
    public static final int DEFAULT_POSITION = -1;

    private int eyePosition = DEFAULT_POSITION;
    private int fangPosition = DEFAULT_POSITION;
    private boolean hideEyes = false;
    private boolean hideFangs = false;

    public int getEyePosition() {
        return eyePosition;
    }

    public void setEyePosition(int eyePosition) {
        this.eyePosition = eyePosition;
    }

    public int getFangPosition() {
        return fangPosition;
    }

    public void setFangPosition(int fangPosition) {
        this.fangPosition = fangPosition;
    }

    public boolean isHideEyes() {
        return hideEyes;
    }

    public void setHideEyes(boolean hideEyes) {
        this.hideEyes = hideEyes;
    }

    public boolean isHideFangs() {
        return hideFangs;
    }

    public void setHideFangs(boolean hideFangs) {
        this.hideFangs = hideFangs;
    }

    public boolean isDefault() {
        return !hideEyes && !hideFangs && eyePosition < 0 && fangPosition < 0;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("EyePosition", eyePosition);
        tag.putInt("FangPosition", fangPosition);
        tag.putBoolean("HideEyes", hideEyes);
        tag.putBoolean("HideFangs", hideFangs);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.eyePosition = tag.contains("EyePosition") ? tag.getInt("EyePosition") : DEFAULT_POSITION;
        this.fangPosition = tag.contains("FangPosition") ? tag.getInt("FangPosition") : DEFAULT_POSITION;
        this.hideEyes = tag.getBoolean("HideEyes");
        this.hideFangs = tag.getBoolean("HideFangs");
    }

    public void copyFrom(FaceCustomizationData other) {
        this.eyePosition = other.eyePosition;
        this.fangPosition = other.fangPosition;
        this.hideEyes = other.hideEyes;
        this.hideFangs = other.hideFangs;
    }
}
