package com.never_albert.vampirismadditions.action;

import de.teamlapen.vampirism.api.entity.player.vampire.DefaultVampireAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * Port of Vampirism 1.7.10 ChangeWeatherSkill as an active vampire action.
 * Costs blood and toggles rain with a 60-second cooldown.
 */
public class ChangeWeatherAction extends DefaultVampireAction {
    private static final int BLOOD_COST = 4;
    private static final int COOLDOWN_TICKS = 60 * 20;

    @Override
    protected boolean activate(IVampirePlayer vampire, ActivationContext context) {
        Player player = vampire.getRepresentingPlayer();
        if (!(player.level() instanceof ServerLevel serverLevel)) return false;
        if (!player.isCreative() && !vampire.useBlood(BLOOD_COST, false)) return false;

        boolean currentlyRaining = serverLevel.isRaining();
        if (currentlyRaining) {
            serverLevel.setWeatherParameters(6000, 0, false, false);
        } else {
            serverLevel.setWeatherParameters(0, 6000, true, false);
        }
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER,
            SoundSource.WEATHER, 0.5F, currentlyRaining ? 1.3F : 0.7F);
        return true;
    }

    @Override
    public int getCooldown(IVampirePlayer vampire) {
        return COOLDOWN_TICKS;
    }

    @Override
    public boolean canBeUsedBy(IVampirePlayer vampire) {
        Player player = vampire.getRepresentingPlayer();
        return player.isCreative() || vampire.getBloodLevel() >= BLOOD_COST;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
