package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.blocks.MedChairBlock;
import de.teamlapen.vampirism.core.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = MedChairBlock.class, remap = false)
public abstract class MedChairBlockMixin {
    private static final int INJECTION_DURATION_TICKS = 10 * 60 * 20;

    @Redirect(
        method = "handleSanguinareInjection",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/effects/SanguinareEffect;addRandom(Lnet/minecraft/world/entity/LivingEntity;ZZ)V"
        ),
        remap = false
    )
    private void vampirismAdditions$setInjectionSanguinareDuration(LivingEntity entity, boolean player, boolean force) {
        if (entity instanceof net.minecraft.world.entity.player.Player p) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.prepareForIndependentConversion(p);
        }
        entity.addEffect(new MobEffectInstance(ModEffects.SANGUINARE.get(), INJECTION_DURATION_TICKS, 0, false, true));
    }
}
