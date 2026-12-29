package com.never_albert.vampirismadditions.action;

import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.hunter.DefaultHunterAction;
import de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Hunter active skill "Inquisitor" (Forge 1.20.1).
 * Highlights all visible vampires in radius (40 blocks) with Glowing and seals their
 * Mist and Freeze actions for 15 seconds. Long cooldown: 3 minutes (3600 ticks).
 */
public class InquisitorAction extends DefaultHunterAction {
    public static final double RADIUS = 40.0D;
    public static final int MARK_DURATION_TICKS = 15 * 20;      // 15 seconds
    public static final int COOLDOWN_TICKS = 3 * 60 * 20;     // 3 minutes (3600 ticks)

    @Override
    protected boolean activate(IHunterPlayer hunter, ActivationContext context) {
        Player player = hunter.getRepresentingPlayer();
        if (!(player.level() instanceof ServerLevel serverLevel)) return false;

        AABB box = player.getBoundingBox().inflate(RADIUS);
        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
            e -> e != player
                && e.isAlive()
                && !e.isSpectator()
                && !e.isInvisible()
                && Helper.isVampire(e)
                && e.distanceToSqr(player) <= RADIUS * RADIUS);

        if (targets.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.inquisitor.none")
                .withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK_DURATION_TICKS, 0, false, true, true));
            target.addEffect(new MobEffectInstance(ModEffects.INQUISITOR_MARK.get(), MARK_DURATION_TICKS, 0, false, true, true));

            if (target instanceof Player targetPlayer) {
                VampirePlayer.getOpt(targetPlayer).ifPresent(vp -> {
                    if (ModActions.MIST.get() instanceof ILastingAction<IVampirePlayer> mist
                        && vp.getActionHandler().isActionActive(mist)) {
                        vp.getActionHandler().deactivateAction(mist);
                    }
                });
                if (targetPlayer instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.vampirism_additions.inquisitor.marked")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                    serverLevel.playSound(null, sp.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9F, 1.35F);
                }
            }

            serverLevel.sendParticles(ParticleTypes.END_ROD,
                target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                18, 0.4D, 0.6D, 0.4D, 0.06D);
        }

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2F, 1.1F);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7F, 1.4F);

        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i) / 24.0D;
            double px = player.getX() + Math.cos(angle) * 2.2D;
            double pz = player.getZ() + Math.sin(angle) * 2.2D;
            serverLevel.sendParticles(ParticleTypes.END_ROD, px, player.getY() + 1.0D, pz, 1, 0.0D, 0.1D, 0.0D, 0.02D);
        }

        player.displayClientMessage(Component.translatable("message.vampirism_additions.inquisitor.activated", targets.size())
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        return true;
    }

    @Override
    public int getCooldown(IHunterPlayer hunter) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
