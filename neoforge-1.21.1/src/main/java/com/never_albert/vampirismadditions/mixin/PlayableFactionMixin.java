package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.entity.factions.PlayableFaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayableFaction.class, remap = false)
public abstract class PlayableFactionMixin {
    @Inject(method = "getHighestReachableLevel", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$allowLevel15(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == VReference.VAMPIRE_FACTION) {
            cir.setReturnValue(15);
        }
    }
}
