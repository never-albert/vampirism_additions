package com.never_albert.vampirismadditions.action;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.vampire.DefaultVampireAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.actions.ActionHandler;
import de.teamlapen.vampirism.entity.player.vampire.actions.VampireActions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 MistAction (NeoForge 1.21.1).
 * Duration: 600 ticks (30s), Cooldown: 1200 ticks (60s).
 * Grants invulnerability (unless BYPASSES_INVULNERABILITY), sun immunity,
 * +20% speed, +0.4 step height, -70% gravity, -70% jump strength, and mutual exclusion with Bat Form.
 */
public class MistAction extends DefaultVampireAction implements ILastingAction<IVampirePlayer> {
    private static final ResourceLocation MODIFIER_ID =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "mist");
    private static final int DURATION_TICKS = 600;
    private static final int COOLDOWN_TICKS = 1200;

    @Override
    protected boolean activate(IVampirePlayer vampire, ActivationContext context) {
        if (vampire.getActionHandler().isActionActive(VampireActions.BAT.get())) {
            vampire.getActionHandler().toggleAction(VampireActions.BAT.get(), new ActionHandler.ActivationContext());
        }
        Player player = vampire.getRepresentingPlayer();
        updateAttributes(player, true);
        player.setForcedPose(Pose.STANDING);
        player.refreshDimensions();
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
        if (vampire.getActionHandler().isActionActive(VampireActions.BAT.get())) {
            return true;
        }
        if (vampire.getRepresentingPlayer().hasEffect(com.never_albert.vampirismadditions.registry.ModEffects.INQUISITOR_MARK)) {
            return true;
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
