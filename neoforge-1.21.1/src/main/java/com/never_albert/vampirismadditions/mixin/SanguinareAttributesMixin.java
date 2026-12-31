package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.effects.SanguinareEffect;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 1:1 backport of Vampirism 2.0 SanguinareMobEffect attribute modifiers (NeoForge 1.21.1):
 * Replaces legacy +2.0 attack damage with -15% movement speed and -4.0 attack damage.
 */
@Mixin(value = SanguinareEffect.class, remap = false)
public abstract class SanguinareAttributesMixin {
    @Redirect(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/effects/SanguinareEffect;addAttributeModifier(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceLocation;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)Lnet/minecraft/world/effect/MobEffect;"
        )
    )
    private MobEffect vampirismAdditions$replaceSanguinareAttributes(
            SanguinareEffect self,
            Holder<Attribute> attribute,
            ResourceLocation id,
            double amount,
            AttributeModifier.Operation operation) {
        self.addAttributeModifier(Attributes.MOVEMENT_SPEED, ModEffects.SANGUINARE.getId(), -0.15D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        return self.addAttributeModifier(Attributes.ATTACK_DAMAGE, ModEffects.SANGUINARE.getId(), -4.0D, AttributeModifier.Operation.ADD_VALUE);
    }
}
