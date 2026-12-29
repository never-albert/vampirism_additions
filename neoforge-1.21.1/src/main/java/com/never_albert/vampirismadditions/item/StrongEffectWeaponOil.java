package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.items.oil.IWeaponOil;
import de.teamlapen.vampirism.items.oil.EffectWeaponOil;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Backport of Vampirism 2.0 amplified strong weapon oils (NeoForge 1.21.1).
 */
public class StrongEffectWeaponOil extends EffectWeaponOil {
    private final Holder<MobEffect> effectHolder;
    private final int effectDuration;
    private final int amplifier;

    public StrongEffectWeaponOil(Holder<MobEffect> effect, int effectDuration, int maxDuration, int amplifier) {
        super(effect, effectDuration, maxDuration);
        this.effectHolder = effect;
        this.effectDuration = effectDuration;
        this.amplifier = amplifier;
    }

    @Override
    public @NotNull MobEffectInstance getEffectInstance() {
        return new MobEffectInstance(this.effectHolder, this.effectDuration, this.amplifier);
    }

    @Override
    public float onHit(ItemStack stack, float amount, IWeaponOil oil, LivingEntity target, LivingEntity source) {
        if (this.effectHolder.value().isInstantenous()) {
            this.effectHolder.value().applyInstantenousEffect(source, source, target, this.amplifier, 1.0D);
        } else {
            target.addEffect(getEffectInstance());
        }
        return amount;
    }
}
