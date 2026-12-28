package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.KingProvider;
import de.teamlapen.vampirism.client.gui.screens.skills.SkillsTabScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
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
    private Component title;

    @Inject(method = "getRemainingPoints", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$showKingPoints(CallbackInfoReturnable<Integer> cir) {
        if (this.minecraft == null || this.minecraft.player == null || this.title == null) return;
        if (this.title.equals(Component.translatable("gui.vampirism_additions.skills.king"))
            || this.title.equals(Component.translatable("gui.vampirism_additions.skills.marshall"))) {
            cir.setReturnValue(KingProvider.getOrDefault(this.minecraft.player).getRoyalSkillPoints());
        }
    }
}
