package com.never_albert.vampirismadditions.rift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent Overworld SavedData for active & expired Blood Rifts (NeoForge 1.21.1).
 */
public class BloodRiftData extends SavedData {
    private static final String DATA_NAME = "vampirism_additions_blood_rifts";
    private static final int MAX_EXPIRED_HISTORY = 64;

    private static final SavedData.Factory<BloodRiftData> FACTORY =
        new SavedData.Factory<>(BloodRiftData::new, BloodRiftData::load);

    public static class ActiveRift {
        public final UUID id;
        public final BlockPos pos;
        public final long spawnGameTime;
        public final Set<UUID> remainingGuardians = new HashSet<>();
        public boolean unlocked = false;
        public boolean claimed = false;

        public ActiveRift(UUID id, BlockPos pos, long spawnGameTime) {
            this.id = id;
            this.pos = pos;
            this.spawnGameTime = spawnGameTime;
        }
    }

    private final List<ActiveRift> activeRifts = new ArrayList<>();
    private final LinkedHashSet<UUID> expiredRifts = new LinkedHashSet<>();
    private long lastBloodMoonRiftDay = -1L;
    private long scheduledRiftTick = -1L;

    public static BloodRiftData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static BloodRiftData load(CompoundTag tag, HolderLookup.Provider provider) {
        BloodRiftData data = new BloodRiftData();
        data.lastBloodMoonRiftDay = tag.contains("LastBloodMoonRiftDay") ? tag.getLong("LastBloodMoonRiftDay") : -1L;
        data.scheduledRiftTick = tag.contains("ScheduledRiftTick") ? tag.getLong("ScheduledRiftTick") : -1L;

        ListTag activeList = tag.getList("ActiveRifts", Tag.TAG_COMPOUND);
        for (int i = 0; i < activeList.size(); i++) {
            CompoundTag rt = activeList.getCompound(i);
            if (!rt.hasUUID("Id")) continue;
            ActiveRift rift = new ActiveRift(
                rt.getUUID("Id"),
                new BlockPos(rt.getInt("X"), rt.getInt("Y"), rt.getInt("Z")),
                rt.getLong("SpawnTime")
            );
            rift.unlocked = rt.getBoolean("Unlocked");
            rift.claimed = rt.getBoolean("Claimed");
            ListTag gList = rt.getList("Guardians", Tag.TAG_STRING);
            for (int j = 0; j < gList.size(); j++) {
                try {
                    rift.remainingGuardians.add(UUID.fromString(gList.getString(j)));
                } catch (IllegalArgumentException ignored) {}
            }
            data.activeRifts.add(rift);
        }

        ListTag expList = tag.getList("ExpiredRifts", Tag.TAG_STRING);
        for (int i = 0; i < expList.size(); i++) {
            try {
                data.expiredRifts.add(UUID.fromString(expList.getString(i)));
            } catch (IllegalArgumentException ignored) {}
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putLong("LastBloodMoonRiftDay", this.lastBloodMoonRiftDay);
        tag.putLong("ScheduledRiftTick", this.scheduledRiftTick);

        ListTag activeList = new ListTag();
        for (ActiveRift rift : this.activeRifts) {
            CompoundTag rt = new CompoundTag();
            rt.putUUID("Id", rift.id);
            rt.putInt("X", rift.pos.getX());
            rt.putInt("Y", rift.pos.getY());
            rt.putInt("Z", rift.pos.getZ());
            rt.putLong("SpawnTime", rift.spawnGameTime);
            rt.putBoolean("Unlocked", rift.unlocked);
            rt.putBoolean("Claimed", rift.claimed);
            ListTag gList = new ListTag();
            for (UUID g : rift.remainingGuardians) {
                gList.add(StringTag.valueOf(g.toString()));
            }
            rt.put("Guardians", gList);
            activeList.add(rt);
        }
        tag.put("ActiveRifts", activeList);

        ListTag expList = new ListTag();
        for (UUID id : this.expiredRifts) {
            expList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("ExpiredRifts", expList);
        return tag;
    }

    public List<ActiveRift> getActiveRifts() {
        return this.activeRifts;
    }

    public ActiveRift findRift(UUID id) {
        for (ActiveRift r : this.activeRifts) {
            if (r.id.equals(id)) return r;
        }
        return null;
    }

    public void addRift(ActiveRift rift) {
        this.activeRifts.add(rift);
        setDirty();
    }

    public void markExpired(UUID id) {
        this.expiredRifts.add(id);
        while (this.expiredRifts.size() > MAX_EXPIRED_HISTORY) {
            var it = this.expiredRifts.iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        setDirty();
    }

    public boolean isExpired(UUID id) {
        return this.expiredRifts.contains(id);
    }

    public long getLastBloodMoonRiftDay() {
        return this.lastBloodMoonRiftDay;
    }

    public void setLastBloodMoonRiftDay(long day) {
        this.lastBloodMoonRiftDay = day;
        setDirty();
    }

    public long getScheduledRiftTick() {
        return this.scheduledRiftTick;
    }

    public void setScheduledRiftTick(long tick) {
        this.scheduledRiftTick = tick;
        setDirty();
    }
}
