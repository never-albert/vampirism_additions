package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager;
import de.teamlapen.vampirism.effects.SanguinareEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1:1 backport of Vampirism 2.0 SanguinareMobEffect.getDisplayName():
 * Displays Sanguinare infection stages I -> II -> III -> IV based on remaining duration ratio.
 */
@Mixin(MobEffect.class)
public abstract class SanguinareEffectMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$appendSanguinareStage(CallbackInfoReturnable<Component> cir) {
        if (!((Object) this instanceof SanguinareEffect)) return;
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        int stage = SanguinareStageManager.getClientStage(player);
        if (stage > 0) {
            Component potency = Component.translatable("potion.potency." + stage);
            if (!potency.getString().isEmpty()) {
                cir.setReturnValue(Component.translatable("potion.withAmplifier", cir.getReturnValue(), potency));
            }
        }
    }
}
