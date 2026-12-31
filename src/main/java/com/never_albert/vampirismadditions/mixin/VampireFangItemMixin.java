package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.items.VampireFangItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = VampireFangItem.class, remap = false)
public abstract class VampireFangItemMixin {
    private static final int VAMPIRE_FANG_DURATION_TICKS = 20 * 60 * 20;

    @Redirect(
        method = "use",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/effects/SanguinareEffect;addRandom(Lnet/minecraft/world/entity/LivingEntity;Z)V",
            remap = false
        ),
        remap = true
    )
    private void vampirismAdditions$setFangSanguinareDuration(LivingEntity entity, boolean player) {
        if (entity instanceof net.minecraft.world.entity.player.Player p) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.prepareForIndependentConversion(p);
        }
        de.teamlapen.vampirism.effects.SanguinareEffectInstance sang = new de.teamlapen.vampirism.effects.SanguinareEffectInstance(VAMPIRE_FANG_DURATION_TICKS);
        if (!de.teamlapen.vampirism.config.VampirismConfig.BALANCE.canCancelSanguinare.get()) {
            sang.setCurativeItems(new java.util.ArrayList<>());
        }
        entity.addEffect(sang);
    }
}
