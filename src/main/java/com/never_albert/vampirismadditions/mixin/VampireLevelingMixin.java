package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.entity.player.vampire.VampireLeveling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = VampireLeveling.class, remap = false)
public abstract class VampireLevelingMixin {
    @Unique
    private static final VampireLeveling.AltarInfusionRequirements VAMPIRISM_ADDITIONS_LEVEL_15 =
        new VampireLeveling.AltarInfusionRequirements(15, 4, 2, 30, 1);

    @Inject(method = "getInfusionRequirement", at = @At("HEAD"), cancellable = true)
    private static void vampirismAdditions$getInfusionRequirement15(
        int targetLevel,
        CallbackInfoReturnable<Optional<VampireLeveling.AltarInfusionRequirements>> cir
    ) {
        if (targetLevel == 15) {
            cir.setReturnValue(Optional.of(VAMPIRISM_ADDITIONS_LEVEL_15));
        }
    }

    @Inject(method = "getLevelRequirement", at = @At("HEAD"), cancellable = true)
    private static void vampirismAdditions$getLevelRequirement15(
        int targetLevel,
        CallbackInfoReturnable<Optional<VampireLeveling.VampireLevelRequirement>> cir
    ) {
        if (targetLevel == 15) {
            cir.setReturnValue(Optional.of(VAMPIRISM_ADDITIONS_LEVEL_15));
        }
    }
}
