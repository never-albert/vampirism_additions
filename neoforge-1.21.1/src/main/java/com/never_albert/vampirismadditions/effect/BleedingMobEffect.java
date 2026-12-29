package com.never_albert.vampirismadditions.effect;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.entity.ExtendedCreature;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 BleedingMobEffect (NeoForge 1.21.1).
 * Deals 0.1F bleeding damage (non-lethal, down to 1 HP) every (5 >> amplifier) ticks,
 * with a 25% chance per damaging tick to drain 1 blood.
 */
public class BleedingMobEffect extends MobEffect {
    public static final ResourceKey<DamageType> BLEEDING_DAMAGE = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "bleeding")
    );

    public BleedingMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x740000);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isInvertedHealAndHarm()) {
            return false;
        }
        if (entity.getHealth() > 1.0F) {
            DamageSource src = entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(BLEEDING_DAMAGE)
                .map(DamageSource::new)
                .orElseGet(() -> entity.damageSources().magic());
            entity.hurt(src, 0.1F);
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
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int j = 5 >> amplifier;
        if (j > 0) {
            return duration % j == 0;
        } else {
            return true;
        }
    }
}
