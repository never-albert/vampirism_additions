package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModSkills;
import com.never_albert.vampirismadditions.util.IUltimateBrewingCapabilities;
import de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "de.teamlapen.vampirism.blockentity.PotionTableBlockEntity$BrewingCapabilities", remap = false)
public abstract class PotionTableBrewingCapabilitiesMixin implements IUltimateBrewingCapabilities {
    @Unique
    private boolean vampirismAdditions$ultimateBrewing;

    @Override
    public boolean vampirismAdditions$hasUltimateBrewing() {
        return this.vampirismAdditions$ultimateBrewing;
    }

    @Override
    public void vampirismAdditions$setUltimateBrewing(boolean value) {
        this.vampirismAdditions$ultimateBrewing = value;
    }

    @Inject(method = "deriveFromHunter", at = @At("TAIL"), remap = false)
    private void vampirismAdditions$deriveUltimateBrewer(IHunterPlayer hunter, CallbackInfo ci) {
        this.vampirismAdditions$ultimateBrewing = hunter.getSkillHandler().isSkillEnabled(ModSkills.ULTIMATE_BREWER.get());
    }

    @Inject(method = "reset", at = @At("TAIL"), remap = false)
    private void vampirismAdditions$resetUltimateBrewer(CallbackInfo ci) {
        this.vampirismAdditions$ultimateBrewing = false;
    }

    @Inject(method = "fromByte", at = @At("TAIL"), remap = false)
    private void vampirismAdditions$fromByteUltimateBrewer(byte data, CallbackInfo ci) {
        this.vampirismAdditions$ultimateBrewing = (data & 64) > 0;
    }

    @Inject(method = "toByte", at = @At("RETURN"), cancellable = true, remap = false)
    private void vampirismAdditions$toByteUltimateBrewer(CallbackInfoReturnable<Byte> cir) {
        if (this.vampirismAdditions$ultimateBrewing) {
            cir.setReturnValue((byte) (cir.getReturnValue() | 64));
        }
    }
}
