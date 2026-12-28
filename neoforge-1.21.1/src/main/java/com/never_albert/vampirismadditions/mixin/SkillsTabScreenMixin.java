package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.compat.BloodlinesCompat;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.api.entity.factions.ISkillTree;
import de.teamlapen.vampirism.client.gui.screens.skills.SkillsTabScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SkillsTabScreen.class, remap = false)
public abstract class SkillsTabScreenMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private Holder<ISkillTree> skillTree;

    @Inject(method = "getRemainingPoints", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$showBloodlinePoints(CallbackInfoReturnable<Integer> cir) {
        if (this.skillTree == null || this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        boolean isSpecialTab = this.skillTree.unwrapKey()
            .map(key -> "vampirism_additions".equals(key.location().getNamespace())
                && ("vampire/king".equals(key.location().getPath()) || "hunter/marshall".equals(key.location().getPath())))
            .orElse(false);
        if (isSpecialTab) {
            cir.setReturnValue(ModAttachments.getKingData(this.minecraft.player).getRoyalSkillPoints());
            return;
        }
        boolean isBloodlinesTab = this.skillTree.unwrapKey()
            .map(key -> "bloodlines".equals(key.location().getNamespace()))
            .orElse(false);
        if (!isBloodlinesTab) {
            return;
        }
        Integer points = BloodlinesCompat.getRemainingSkillPoints(this.minecraft.player);
        if (points != null) {
            cir.setReturnValue(points);
        }
    }
}
