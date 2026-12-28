package com.never_albert.vampirismadditions.action;

import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.vampire.DefaultVampireAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/**
 * Backport of Vampirism 26.1.2 MistAction (Forge 1.20.1).
 */
public class MistAction extends DefaultVampireAction implements ILastingAction<IVampirePlayer> {
    private static final UUID SPEED_MOD_ID = UUID.fromString("9b3e84d1-6f1b-4c55-a1d4-224d84d10101");
    private static final UUID STEP_MOD_ID = UUID.fromString("9b3e84d1-6f1b-4c55-a1d4-224d84d10102");
    private static final UUID GRAVITY_MOD_ID = UUID.fromString("9b3e84d1-6f1b-4c55-a1d4-224d84d10103");
    private static final int DURATION_TICKS = 10 * 20;
    private static final int COOLDOWN_TICKS = 20 * 20;

    @Override
    protected boolean activate(IVampirePlayer vampire, ActivationContext context) {
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, true);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, DURATION_TICKS, 0, false, false, true));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.45F, 0.6F);
        return true;
    }

    @Override
    public void onActivatedClient(IVampirePlayer vampire) {}

    @Override
    public void onDeactivated(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, false);
        player.removeEffect(MobEffects.INVISIBILITY);
    }

    @Override
    public void onReActivated(IVampirePlayer vampire) {
        updateAttributes(vampire.getRepresentingPlayer(), true);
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
        apply(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_MOD_ID, "vampirism_additions_mist_speed", enabled, 0.2D, AttributeModifier.Operation.MULTIPLY_BASE);
        apply(player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get()), STEP_MOD_ID, "vampirism_additions_mist_step", enabled, 0.4D, AttributeModifier.Operation.ADDITION);
        apply(player.getAttribute(ForgeMod.ENTITY_GRAVITY.get()), GRAVITY_MOD_ID, "vampirism_additions_mist_gravity", enabled, -0.7D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void apply(AttributeInstance inst, UUID id, String name, boolean enabled, double amount, AttributeModifier.Operation op) {
        if (inst == null) return;
        inst.removeModifier(id);
        if (enabled) {
            inst.addPermanentModifier(new AttributeModifier(id, name, amount, op));
        }
    }
}
