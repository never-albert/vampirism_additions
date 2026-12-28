package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.api.items.oil.IWeaponOil;
import de.teamlapen.vampirism.items.oil.WeaponOil;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Backport of Vampirism 2.0 specialty combat oils (Forge 1.20.1).
 */
public class SpecialWeaponOil extends WeaponOil {
    public enum Kind {
        BLEEDING,
        GARLIC,
        SPITFIRE,
        VAMPIRE_KILLER
    }

    private final Kind kind;

    public SpecialWeaponOil(int color, int maxDuration, Kind kind) {
        super(color, maxDuration);
        this.kind = kind;
    }

    @Override
    public float onHit(ItemStack stack, float amount, IWeaponOil oil, LivingEntity target, LivingEntity source) {
        switch (this.kind) {
            case BLEEDING -> {
                target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), 100, 0));
                return amount;
            }
            case GARLIC -> {
                if (Helper.isVampire(target)) {
                    target.addEffect(new MobEffectInstance(de.teamlapen.vampirism.core.ModEffects.GARLIC.get(), 200, 0));
                    return amount + 2.5F;
                }
                return amount;
            }
            case SPITFIRE -> {
                target.setSecondsOnFire(5);
                return amount + 2.0F;
            }
            case VAMPIRE_KILLER -> {
                if (Helper.isVampire(target)) {
                    target.addEffect(new MobEffectInstance(de.teamlapen.vampirism.core.ModEffects.GARLIC.get(), 120, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), 80, 1));
                    return amount + 6.0F;
                }
                return amount;
            }
        }
        return amount;
    }
}
