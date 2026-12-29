package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.heritage.HeritageManager;
import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VampirePlayer.class, remap = false)
public abstract class VampirePlayerHeritageMixin {

    @Inject(method = "tryInfect", at = @At("RETURN"))
    private void vampirismAdditions$onTryInfect(IVampire vampire, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            VampirePlayer self = (VampirePlayer) (Object) this;
            if (self.getRepresentingPlayer() instanceof ServerPlayer sp) {
                HeritageManager.prepareForVampireConversion(sp, vampire);
            }
        }
    }

    @Inject(method = "onSanguinareFinished", at = @At("HEAD"))
    private void vampirismAdditions$onSanguinareStart(CallbackInfo ci) {
        VampirePlayer self = (VampirePlayer) (Object) this;
        if (self.getRepresentingPlayer() instanceof ServerPlayer sp) {
            HeritageManager.beginSanguinareCompletion(sp);
        }
    }

    @Inject(method = "onSanguinareFinished", at = @At("RETURN"))
    private void vampirismAdditions$onSanguinareEnd(CallbackInfo ci) {
        VampirePlayer self = (VampirePlayer) (Object) this;
        if (self.getRepresentingPlayer() instanceof ServerPlayer sp) {
            HeritageManager.cancelPendingTransition(sp);
        }
    }

    @Inject(method = "onLevelChanged", at = @At("TAIL"))
    private void vampirismAdditions$onLevelChanged(int newLevel, int oldLevel, CallbackInfo ci) {
        VampirePlayer self = (VampirePlayer) (Object) this;
        if (self.getRepresentingPlayer() instanceof ServerPlayer sp) {
            if (newLevel > 0) {
                HeritageManager.completeVampireTransition(sp);
            } else if (oldLevel > 0) {
                HeritageManager.leaveHeritage(sp);
            }
        }
    }
}
