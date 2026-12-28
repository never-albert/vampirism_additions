package com.never_albert.vampirismadditions.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

/**
 * Optional reflection bridge for saving and restoring Bloodlines data (id, rank, skills)
 * and reading remaining perk points in Forge 1.20.1 without adding a hard dependency.
 */
public final class BloodlinesCompat {
    public static final String TAG_BLOODLINE_ID = "BloodlineId";
    public static final String TAG_BLOODLINE_RANK = "BloodlineRank";
    public static final String TAG_BLOODLINE_SKILLS = "BloodlineSkills";

    private BloodlinesCompat() {}

    public static void saveBloodline(ServerPlayer player, CompoundTag data) {
        try {
            Class<?> mgrCls = Class.forName("com.thedrofdoctoring.bloodlines.capabilities.bloodlines.BloodlineManager");
            Object mgr = mgrCls.getMethod("get", Player.class).invoke(null, player);
            if (mgr == null) return;

            ResourceLocation blId = (ResourceLocation) mgrCls.getMethod("getBloodlineId").invoke(mgr);
            int rank = (Integer) mgrCls.getMethod("getRank").invoke(mgr);
            if (blId == null || rank <= 0) return;

            data.putString(TAG_BLOODLINE_ID, blId.toString());
            data.putInt(TAG_BLOODLINE_RANK, rank);

            Object skillHandler = mgrCls.getMethod("getSkillHandler").invoke(mgr);
            if (skillHandler != null) {
                try {
                    Method ser = skillHandler.getClass().getMethod("serializeNBT");
                    CompoundTag skillsTag = (CompoundTag) ser.invoke(skillHandler);
                    if (skillsTag != null) {
                        data.put(TAG_BLOODLINE_SKILLS, skillsTag);
                    }
                } catch (NoSuchMethodException ignored) {
                    Method ser = skillHandler.getClass().getMethod("serializeNBT", CompoundTag.class);
                    CompoundTag skillsTag = (CompoundTag) ser.invoke(skillHandler, new CompoundTag());
                    if (skillsTag != null) {
                        data.put(TAG_BLOODLINE_SKILLS, skillsTag);
                    }
                }
            }
        } catch (ClassNotFoundException ignored) {
            // Bloodlines not installed
        } catch (Throwable ignored) {}
    }

    public static void restoreBloodline(ServerPlayer player, CompoundTag data) {
        if (!data.contains(TAG_BLOODLINE_ID)) return;
        try {
            ResourceLocation blId = ResourceLocation.tryParse(data.getString(TAG_BLOODLINE_ID));
            if (blId == null) return;
            int rank = Math.max(1, data.getInt(TAG_BLOODLINE_RANK));

            Class<?> helperCls = Class.forName("com.thedrofdoctoring.bloodlines.capabilities.bloodlines.BloodlineHelper");
            Class<?> iBloodlineCls = Class.forName("com.thedrofdoctoring.bloodlines.capabilities.bloodlines.IBloodline");
            Object bloodline = helperCls.getMethod("getBloodlineById", ResourceLocation.class).invoke(null, blId);
            if (bloodline == null) return;

            Class<?> mgrCls = Class.forName("com.thedrofdoctoring.bloodlines.capabilities.bloodlines.BloodlineManager");
            Object mgr = mgrCls.getMethod("get", Player.class).invoke(null, player);
            if (mgr == null) return;

            mgrCls.getMethod("setBloodline", iBloodlineCls).invoke(mgr, bloodline);
            mgrCls.getMethod("setRank", int.class).invoke(mgr, rank);

            if (data.contains(TAG_BLOODLINE_SKILLS)) {
                Object skillHandler = mgrCls.getMethod("getSkillHandler").invoke(mgr);
                if (skillHandler != null) {
                    Method deser = skillHandler.getClass().getMethod("deserializeNBT", CompoundTag.class);
                    deser.invoke(skillHandler, data.getCompound(TAG_BLOODLINE_SKILLS));
                }
            }

            mgrCls.getMethod("onBloodlineChange", iBloodlineCls, int.class).invoke(mgr, bloodline, rank);
        } catch (ClassNotFoundException ignored) {
            // Bloodlines not installed
        } catch (Throwable ignored) {}
    }

    public static Integer getRemainingSkillPoints(Player player) {
        if (player == null) return null;
        try {
            Class<?> mgrCls = Class.forName("com.thedrofdoctoring.bloodlines.capabilities.bloodlines.BloodlineManager");
            Object mgr = mgrCls.getMethod("get", Player.class).invoke(null, player);
            if (mgr == null) return null;
            Object skillHandler = mgrCls.getMethod("getSkillHandler").invoke(mgr);
            if (skillHandler == null) return null;
            return (Integer) skillHandler.getClass().getMethod("getRemainingSkillPoints").invoke(skillHandler);
        } catch (ClassNotFoundException ignored) {
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
