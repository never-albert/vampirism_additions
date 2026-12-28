package com.never_albert.vampirismadditions.bloodmoon;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class BloodMoonData extends SavedData {
    private static final String DATA_NAME = "vampirism_additions_bloodmoon";
    private static final SavedData.Factory<BloodMoonData> FACTORY =
        new SavedData.Factory<>(BloodMoonData::new, BloodMoonData::load);

    private boolean active = false;
    private boolean pendingNextNight = false;
    private double chance = 15.0D;
    private double effectsRatio = 1.0D;
    private double lootMultiplier = 2.0D;
    private double xpMultiplier = 2.0D;
    private double extraSpawnChance = 0.35D;
    private long lastNightChecked = -1L;

    public static BloodMoonData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            overworld = level;
        }
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static BloodMoonData load(CompoundTag tag, HolderLookup.Provider provider) {
        BloodMoonData data = new BloodMoonData();
        data.active = tag.getBoolean("Active");
        data.pendingNextNight = tag.getBoolean("PendingNextNight");
        if (tag.contains("Chance")) data.chance = tag.getDouble("Chance");
        if (tag.contains("EffectsRatio")) data.effectsRatio = tag.getDouble("EffectsRatio");
        if (tag.contains("LootMultiplier")) data.lootMultiplier = tag.getDouble("LootMultiplier");
        if (tag.contains("XpMultiplier")) data.xpMultiplier = tag.getDouble("XpMultiplier");
        if (tag.contains("ExtraSpawnChance")) data.extraSpawnChance = tag.getDouble("ExtraSpawnChance");
        if (tag.contains("LastNightChecked")) data.lastNightChecked = tag.getLong("LastNightChecked");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("Active", active);
        tag.putBoolean("PendingNextNight", pendingNextNight);
        tag.putDouble("Chance", chance);
        tag.putDouble("EffectsRatio", effectsRatio);
        tag.putDouble("LootMultiplier", lootMultiplier);
        tag.putDouble("XpMultiplier", xpMultiplier);
        tag.putDouble("ExtraSpawnChance", extraSpawnChance);
        tag.putLong("LastNightChecked", lastNightChecked);
        return tag;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
        setDirty();
    }

    public boolean isPendingNextNight() {
        return pendingNextNight;
    }

    public void setPendingNextNight(boolean pendingNextNight) {
        this.pendingNextNight = pendingNextNight;
        setDirty();
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = chance;
        setDirty();
    }

    public double getEffectsRatio() {
        return effectsRatio;
    }

    public void setEffectsRatio(double effectsRatio) {
        this.effectsRatio = effectsRatio;
        setDirty();
    }

    public double getLootMultiplier() {
        return lootMultiplier;
    }

    public double getXpMultiplier() {
        return xpMultiplier;
    }

    public double getExtraSpawnChance() {
        return extraSpawnChance;
    }

    public long getLastNightChecked() {
        return lastNightChecked;
    }

    public void setLastNightChecked(long lastNightChecked) {
        this.lastNightChecked = lastNightChecked;
        setDirty();
    }
}
