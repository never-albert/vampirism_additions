package com.never_albert.vampirismadditions.action;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.vampire.DefaultVampireAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Backport of Vampirism 26.1.2 MistAction (King skill tree).
 * Shifts the vampire into drifting mist with +20% speed, +0.4 step height,
 * -70% gravity, -70% jump strength, invisibility, and mist particles.
 */
public class MistAction extends DefaultVampireAction implements ILastingAction<IVampirePlayer> {
    private static final ResourceLocation MODIFIER_ID =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "mist");
    private static final int DURATION_TICKS = 10 * 20;
    private static final int COOLDOWN_TICKS = 20 * 20;

    @Override
    protected boolean activate(IVampirePlayer vampire, ActivationContext context) {
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, true);
        player.setForcedPose(Pose.STANDING);
        player.refreshDimensions();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DURATION_TICKS, 0, false, false, true));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.45F, 0.6F);
        return true;
    }

    @Override
    public void onActivatedClient(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        player.setForcedPose(Pose.STANDING);
        player.refreshDimensions();
    }

    @Override
    public void onDeactivated(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, false);
        player.setForcedPose(null);
        player.refreshDimensions();
        player.removeEffect(MobEffects.INVISIBILITY);
    }

    @Override
    public void onReActivated(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, true);
        player.setForcedPose(Pose.STANDING);
        player.refreshDimensions();
    }

    @Override
    public boolean onUpdate(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        if (player.level() instanceof ServerLevel serverLevel && player.tickCount % 2 == 0) {
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                player.getX(), player.getY() + 0.9D, player.getZ(),
                4, 0.35D, 0.45D, 0.35D, 0.01D);
            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                player.getX(), player.getY() + 0.5D, player.getZ(),
                1, 0.25D, 0.25D, 0.25D, 0.005D);
        }
        return false;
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

    private static void updateAttributes(Player player, boolean enabled) {
        apply(player.getAttribute(Attributes.MOVEMENT_SPEED), enabled, 0.2D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player.getAttribute(Attributes.STEP_HEIGHT), enabled, 0.4D, AttributeModifier.Operation.ADD_VALUE);
        apply(player.getAttribute(Attributes.GRAVITY), enabled, -0.7D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        apply(player.getAttribute(Attributes.JUMP_STRENGTH), enabled, -0.7D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void apply(AttributeInstance inst, boolean enabled, double amount, AttributeModifier.Operation op) {
        if (inst == null) return;
        inst.removeModifier(MODIFIER_ID);
        if (enabled) {
            inst.addPermanentModifier(new AttributeModifier(MODIFIER_ID, amount, op));
        }
    }
}
