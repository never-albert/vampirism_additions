package com.never_albert.vampirismadditions.action;

import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.vampire.DefaultVampireAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Backport of Vampirism 26.1.2 AuraOfDarknessAction (King skill tree).
 * Shields nearby vampires (10x4x10 radius) from the sun with full Sunscreen
 * protection and surrounds the area with dark ash particles.
 */
public class AuraOfDarknessAction extends DefaultVampireAction implements ILastingAction<IVampirePlayer> {
    private static final int DURATION_TICKS = 15 * 20;
    private static final int COOLDOWN_TICKS = 30 * 20;

    @Override
    protected boolean activate(IVampirePlayer vampire, ActivationContext context) {
        Player player = vampire.getRepresentingPlayer();
        player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.35F, 0.55F);
        applyAura(player);
        return true;
    }

    @Override
    public void onActivatedClient(IVampirePlayer vampire) {}

    @Override
    public void onDeactivated(IVampirePlayer vampire) {}

    @Override
    public void onReActivated(IVampirePlayer vampire) {}

    @Override
    public boolean onUpdate(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        if (player.tickCount % 40 == 0) {
            applyAura(player);
        }
        if (player.level() instanceof ServerLevel serverLevel && player.tickCount % 4 == 0) {
            double px = player.getX();
            double py = player.getY() + 0.6D;
            double pz = player.getZ();
            for (int i = 0; i < 6; i++) {
                double angle = serverLevel.random.nextDouble() * Math.PI * 2.0D;
                double radius = 1.5D + serverLevel.random.nextDouble() * 4.5D;
                serverLevel.sendParticles(ParticleTypes.ASH,
                    px + Math.cos(angle) * radius, py + serverLevel.random.nextDouble() * 1.8D, pz + Math.sin(angle) * radius,
                    2, 0.3D, 0.3D, 0.3D, 0.01D);
                serverLevel.sendParticles(ParticleTypes.SQUID_INK,
                    px + Math.cos(angle) * (radius * 0.5D), py + 0.5D, pz + Math.sin(angle) * (radius * 0.5D),
                    1, 0.2D, 0.2D, 0.2D, 0.01D);
            }
        }
        return false;
    }

    private static void applyAura(Player player) {
        List<Entity> entities = player.level().getEntities((Entity) null,
            new AABB(player.blockPosition()).inflate(10, 4, 10), Helper::isVampire);
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(ModEffects.SUNSCREEN, 5 * 20, 5, true, true, true));
            }
        }
    }

    @Override
    public int getDuration(IVampirePlayer vampire) {
        return DURATION_TICKS;
    }

    @Override
    public int getCooldown(IVampirePlayer vampire) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
