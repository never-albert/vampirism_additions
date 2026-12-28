package com.never_albert.vampirismadditions.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Optional reflection bridge for saving and restoring Vampiric Ageing data
 * (age rank, rank progress, age type, and type state) in the Receiver Injection
 * without adding a hard dependency on Vampiric Ageing.
 */
public final class VampiricAgeingCompat {
    public static final String TAG_AGE_RANK = "AgeRank";
    public static final String TAG_AGE_PROGRESS = "AgeProgress";
    public static final String TAG_AGE_NBT = "AgeNbt";

    private VampiricAgeingCompat() {}

    public static void saveAge(ServerPlayer player, CompoundTag data) {
        try {
            Class<?> mgrCls = Class.forName("com.thedrofdoctoring.vampiricageing.capabilities.AgeingManager");
            Object mgr = mgrCls.getMethod("getAge", Player.class).invoke(null, player);
            if (mgr == null) return;

            int rank = (Integer) mgrCls.getMethod("getAge").invoke(mgr);
            int progress = (Integer) mgrCls.getMethod("getRankProgress").invoke(mgr);
            if (rank <= 0 && progress <= 0) return;

            data.putInt(TAG_AGE_RANK, rank);
            data.putInt(TAG_AGE_PROGRESS, progress);

            Method ser = mgrCls.getMethod("serializeNBT", HolderLookup.Provider.class);
            CompoundTag ageTag = (CompoundTag) ser.invoke(mgr, player.registryAccess());
            if (ageTag != null && !ageTag.isEmpty()) {
                data.put(TAG_AGE_NBT, ageTag);
            }
        } catch (ClassNotFoundException ignored) {
            // Vampiric Ageing not installed
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings("unchecked")
    public static void restoreAge(ServerPlayer player, CompoundTag data) {
        if (!data.contains(TAG_AGE_RANK) && !data.contains(TAG_AGE_NBT, Tag.TAG_COMPOUND)) return;
        try {
            Class<?> mgrCls = Class.forName("com.thedrofdoctoring.vampiricageing.capabilities.AgeingManager");
            Object mgr = mgrCls.getMethod("getAge", Player.class).invoke(null, player);
            if (mgr == null) return;

            if (data.contains(TAG_AGE_NBT, Tag.TAG_COMPOUND)) {
                Method deser = mgrCls.getMethod("deserializeNBT", HolderLookup.Provider.class, CompoundTag.class);
                deser.invoke(mgr, player.registryAccess(), data.getCompound(TAG_AGE_NBT));
            } else {
                int rank = Math.max(0, data.getInt(TAG_AGE_RANK));
                int progress = Math.max(0, data.getInt(TAG_AGE_PROGRESS));
                mgrCls.getMethod("setAge", int.class).invoke(mgr, rank);
                mgrCls.getMethod("setRankProgress", int.class).invoke(mgr, progress);
            }

            // Reapply age skills & attributes explicitly (onAgeChange skips them if oldType == null or == newType)
            int restoredRank = (Integer) mgrCls.getMethod("getAge").invoke(mgr);
            Object type = mgrCls.getMethod("getAgeType").invoke(mgr);
            if (type != null) {
                Class<?> iAgeTypeCls = Class.forName("com.thedrofdoctoring.vampiricageing.capabilities.ageing.IAgeType");
                mgrCls.getMethod("setType", iAgeTypeCls).invoke(mgr, type);
                iAgeTypeCls.getMethod("handleSkills", int.class, ServerPlayer.class).invoke(type, restoredRank, player);

                Method getAttrs = iAgeTypeCls.getMethod("getAgeAttributes", int.class, Player.class, boolean.class);
                Object attrsObj = getAttrs.invoke(type, restoredRank, player, true);
                if (attrsObj instanceof Map<?, ?> attrs) {
                    for (Map.Entry<?, ?> entry : attrs.entrySet()) {
                        if (entry.getKey() instanceof Holder<?> holder && entry.getValue() instanceof AttributeModifier mod) {
                            AttributeInstance inst = player.getAttribute((Holder<Attribute>) holder);
                            if (inst != null) {
                                inst.addOrUpdateTransientModifier(mod);
                            }
                        }
                    }
                }
            }

            mgrCls.getMethod("sync", boolean.class).invoke(mgr, true);
        } catch (ClassNotFoundException ignored) {
            // Vampiric Ageing not installed
        } catch (Throwable ignored) {}
    }
}
