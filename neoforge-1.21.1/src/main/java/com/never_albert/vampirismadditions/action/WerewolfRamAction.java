package com.never_albert.vampirismadditions.action;

import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 1:1 Port of Howling Moon 1.12.2 Ram passive skill (NeoForge 1.21.1).
 * While sprinting in a transformed werewolf form, living entities you collide with
 * are knocked back and stunned (using Werewolves' native Stun effect + Slowness).
 */
public final class WerewolfRamAction {
    private static final ResourceLocation WEREWOLF_STUN_ID = ResourceLocation.fromNamespaceAndPath("werewolves", "stun");
    private static final String RAM_COOLDOWN_TAG = "va_ram_stun_cd";
    private static final int STUN_DURATION_TICKS = 60;      // 3 seconds
    private static final int PER_TARGET_COOLDOWN = 65;      // prevents re-stunning same target immediately

    private static volatile boolean reflectionInit = false;
    private static Method getFormMethod = null;
    private static Method isTransformedMethod = null;

    private WerewolfRamAction() {}

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void tickPassiveRam(ServerPlayer player) {
        if (!player.isSprinting() || player.isSpectator() || player.isPassenger() || !player.isAlive()) {
            return;
        }
        if (ModSkills.WEREWOLF_RAM == null || !ModList.get().isLoaded("werewolves")) {
            return;
        }
        FactionPlayerHandler handler = FactionPlayerHandler.get(player);
        IPlayableFaction<?> faction = handler.getCurrentFaction();
        if (faction == null || faction.getID() == null || !faction.getID().getPath().contains("werewolf")) {
            return;
        }
        IFactionPlayer<?> factionPlayer = handler.getCurrentFactionPlayer().orElse(null);
        if (factionPlayer == null) return;

        ISkill ramSkill = ModSkills.WEREWOLF_RAM.get();
        if (!factionPlayer.getSkillHandler().isSkillEnabled(ramSkill)) {
            return;
        }
        if (!isWerewolfTransformed(factionPlayer)) {
            return;
        }

        ServerLevel serverLevel = player.serverLevel();
        long now = serverLevel.getGameTime();
        boolean pvpAllowed = serverLevel.getServer().isPvpAllowed();

        AABB box = player.getBoundingBox().inflate(0.85D, 0.25D, 0.85D);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (e == player || !e.isAlive() || e.isSpectator()) return false;
            if (e instanceof Player && !pvpAllowed) return false;
            if (e instanceof TamableAnimal tame && tame.isOwnedBy(player)) return false;
            return e.getPersistentData().getLong(RAM_COOLDOWN_TAG) <= now;
        });

        if (victims.isEmpty()) return;

        for (LivingEntity target : victims) {
            target.getPersistentData().putLong(RAM_COOLDOWN_TAG, now + PER_TARGET_COOLDOWN);

            double dx = player.getX() - target.getX();
            double dz = player.getZ() - target.getZ();
            if (dx * dx + dz * dz < 1.0E-4D) {
                Vec3 look = player.getLookAngle();
                dx = -look.x;
                dz = -look.z;
            }

            if (target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
                targetPlayer.disableShield();
            }

            // Knock back away from the sprinting werewolf (matches Howling Moon EntityStun.knockBack(1.0F, dx, dz))
            target.knockback(1.25D, dx, dz);
            Vec3 vel = target.getDeltaMovement();
            target.setDeltaMovement(vel.x, Math.max(vel.y, 0.42D), vel.z);
            target.hurtMarked = true;

            // Apply Werewolves native Stun effect + Slowness so target is properly stunned
            BuiltInRegistries.MOB_EFFECT.getHolder(WEREWOLF_STUN_ID).ifPresent(
                stun -> target.addEffect(new MobEffectInstance(stun, STUN_DURATION_TICKS, 0))
            );
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_DURATION_TICKS, 4));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN_DURATION_TICKS, 0));

            serverLevel.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.85F);
            serverLevel.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 0.5D, target.getZ(), 8, 0.3D, 0.2D, 0.3D, 0.05D);
            serverLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.08D);
        }
    }

    private static boolean isWerewolfTransformed(IFactionPlayer<?> factionPlayer) {
        if (!reflectionInit) {
            reflectionInit = true;
            try {
                getFormMethod = factionPlayer.getClass().getMethod("getForm");
                Object form = getFormMethod.invoke(factionPlayer);
                if (form != null) {
                    isTransformedMethod = form.getClass().getMethod("isTransformed");
                }
            } catch (Throwable ignored) {
                getFormMethod = null;
                isTransformedMethod = null;
            }
        }
        if (getFormMethod != null && isTransformedMethod != null) {
            try {
                Object form = getFormMethod.invoke(factionPlayer);
                if (form != null) {
                    return Boolean.TRUE.equals(isTransformedMethod.invoke(form));
                }
            } catch (Throwable ignored) {
                return true;
            }
        }
        return true;
    }
}
