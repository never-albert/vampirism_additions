package com.never_albert.vampirismadditions.sanguinare;

import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModEffects;
import com.never_albert.vampirismadditions.registry.ModParticles;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 1:1 backport of Vampirism 2.0 InfectionStatus visible Sanguinare stages (NeoForge 1.21.1).
 * Preserves our addon's custom durations (Weak Fang 35m, Fang 20m, Injection 10m).
 *
 * Stages by remaining duration ratio (duration / totalTicks):
 * - Stage 0 (100% -> 50%): Sanguinare Vampiris (2% chance/sec Nausea)
 * - Stage 1 (<= 50%):      Sanguinare Vampiris II  (+ Hunger until end)
 * - Stage 2 (<= 25%):      Sanguinare Vampiris III (+ Sun Sensitivity until end)
 * - Stage 3 (<= 10%):      Sanguinare Vampiris IV  (+ Exposed until end)
 */
public final class SanguinareStageManager {
    private static final String KEY_TOTAL_TICKS = "va_sanguinare_total_ticks";
    private static final String KEY_APPLIED_MASK = "va_sanguinare_applied_mask";

    private static final int MASK_HUNGER = 1;
    private static final int MASK_SUN_SENSITIVITY = 2;
    private static final int MASK_EXPOSED = 4;

    private static volatile int clientTotalTicks = 0;

    private SanguinareStageManager() {}

    public static void setClientTotalTicks(int totalTicks) {
        clientTotalTicks = Math.max(0, totalTicks);
    }

    public static void clearClient() {
        clientTotalTicks = 0;
    }

    public static int getClientStage(Player player) {
        if (player == null) return 0;
        MobEffectInstance effect = player.getEffect(de.teamlapen.vampirism.core.ModEffects.SANGUINARE);
        if (effect == null) return 0;
        int duration = effect.getDuration();
        int total = clientTotalTicks;
        if (total <= 0 || duration > total) {
            total = duration;
        }
        if (total <= 0) return 0;
        float progress = duration / (float) total;
        if (progress <= 0.1F) return 3;
        if (progress <= 0.25F) return 2;
        if (progress <= 0.5F) return 1;
        return 0;
    }

    public static void syncToPlayer(ServerPlayer player) {
        int total = player.getPersistentData().getInt(KEY_TOTAL_TICKS);
        ModNetwork.sendSanguinareTotalTicks(player, total);
    }

    public static void onSanguinareAdded(LivingEntity entity, MobEffectInstance added) {
        if (entity.level().isClientSide) return;
        CompoundTag data = entity.getPersistentData();
        int duration = added.getDuration();
        if (data.getInt(KEY_TOTAL_TICKS) <= 0) {
            data.putInt(KEY_TOTAL_TICKS, duration);
            data.putInt(KEY_APPLIED_MASK, 0);
            if (entity instanceof ServerPlayer sp) {
                ModNetwork.sendSanguinareTotalTicks(sp, duration);
            }
        }
    }

    public static void onSanguinareRemoved(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        CompoundTag data = entity.getPersistentData();
        if (data.getInt(KEY_TOTAL_TICKS) > 0 || data.getInt(KEY_APPLIED_MASK) != 0) {
            cleanupStageEffects(entity, data);
        }
    }

    public static void tickServerEntity(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;
        if (!entity.isAlive()) return;
        if (entity.tickCount % 20 != 0) return;

        CompoundTag data = entity.getPersistentData();
        MobEffectInstance effect = entity.getEffect(de.teamlapen.vampirism.core.ModEffects.SANGUINARE);
        if (effect == null) {
            if (data.getInt(KEY_TOTAL_TICKS) > 0 || data.getInt(KEY_APPLIED_MASK) != 0) {
                cleanupStageEffects(entity, data);
            }
            return;
        }

        int duration = effect.getDuration();
        int total = data.getInt(KEY_TOTAL_TICKS);
        if (total <= 0 || duration > total) {
            total = duration;
            data.putInt(KEY_TOTAL_TICKS, total);
            if (entity instanceof ServerPlayer sp) {
                ModNetwork.sendSanguinareTotalTicks(sp, total);
            }
        }

        if (duration <= 21) {
            cleanupStageEffects(entity, data);
            return;
        }

        float progress = duration / (float) total;
        int mask = data.getInt(KEY_APPLIED_MASK);

        if (progress <= 0.5F) {
            if (addEffectUntilEnd(entity, MobEffects.HUNGER)) {
                mask |= MASK_HUNGER;
            }
            if (progress <= 0.25F) {
                if (addEffectUntilEnd(entity, ModEffects.SUN_SENSITIVITY)) {
                    mask |= MASK_SUN_SENSITIVITY;
                }
                if (progress <= 0.1F) {
                    if (addEffectUntilEnd(entity, ModEffects.EXPOSED)) {
                        mask |= MASK_EXPOSED;
                    }
                }
            }
        }
        data.putInt(KEY_APPLIED_MASK, mask);

        if (entity.getRandom().nextFloat() < 0.02F) {
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120));
        }

        // Spawn 2.0 custom Sanguinare infection particles around the infected entity
        if (entity.getRandom().nextFloat() < 0.65F) {
            serverLevel.sendParticles(
                ModParticles.SANGUINARE.get(),
                entity.getX(),
                entity.getY() + entity.getBbHeight() * 0.55D,
                entity.getZ(),
                2,
                entity.getBbWidth() * 0.45D,
                entity.getBbHeight() * 0.35D,
                entity.getBbWidth() * 0.45D,
                0.02D
            );
        }
    }

    private static boolean addEffectUntilEnd(LivingEntity entity, Holder<MobEffect> effect) {
        if (entity.getEffect(effect) == null) {
            entity.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            return true;
        }
        return false;
    }

    private static void cleanupStageEffects(LivingEntity entity, CompoundTag data) {
        int mask = data.getInt(KEY_APPLIED_MASK);
        if ((mask & MASK_HUNGER) != 0) {
            entity.removeEffect(MobEffects.HUNGER);
        }
        if ((mask & MASK_SUN_SENSITIVITY) != 0) {
            entity.removeEffect(ModEffects.SUN_SENSITIVITY);
        }
        if ((mask & MASK_EXPOSED) != 0) {
            entity.removeEffect(ModEffects.EXPOSED);
        }
        data.remove(KEY_TOTAL_TICKS);
        data.remove(KEY_APPLIED_MASK);
        if (entity instanceof ServerPlayer sp) {
            ModNetwork.sendSanguinareTotalTicks(sp, 0);
        }
    }
}
