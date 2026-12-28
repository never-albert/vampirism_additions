package com.never_albert.vampirismadditions.effect;

import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.entity.ExtendedCreature;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;

/**
 * Backport of Vampirism 2.0 Bleeding MobEffect (Forge 1.20.1).
 */
public class BleedingMobEffect extends MobEffect {
    public BleedingMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xAA0000);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isInvertedHealAndHarm()) {
            return;
        }
        if (entity.getHealth() > 1.0F) {
            entity.hurt(entity.damageSources().magic(), 1.0F);
            if (entity.getRandom().nextInt(4) == 0) {
                if (Helper.isVampire(entity)) {
                    if (entity instanceof Player player) {
                        VampirePlayer.getOpt(player).ifPresent(vp -> vp.useBlood(1, true));
                    } else if (entity instanceof IVampire vampire) {
                        vampire.useBlood(1, true);
                    }
                } else if (entity instanceof PathfinderMob mob) {
                    ExtendedCreature.getSafe(mob).ifPresent(creature -> creature.setBlood(Math.max(0, creature.getBlood() - 1)));
                }
            }
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        int interval = Math.max(1, 20 >> Math.min(3, amplifier));
        return duration % interval == 0;
    }
}
