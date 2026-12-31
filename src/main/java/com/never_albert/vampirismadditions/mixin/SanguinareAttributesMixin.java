package com.never_albert.vampirismadditions.mixin;

import de.teamlapen.vampirism.effects.SanguinareEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 1:1 backport of Vampirism 2.0 SanguinareMobEffect attribute modifiers (Forge 1.20.1):
 * Replaces legacy +2.0 attack damage with -15% movement speed and -4.0 attack damage.
 */
@Mixin(value = SanguinareEffect.class, remap = false)
public abstract class SanguinareAttributesMixin {
    @Redirect(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lde/teamlapen/vampirism/effects/SanguinareEffect;addAttributeModifier(Lnet/minecraft/world/entity/ai/attributes/Attribute;Ljava/lang/String;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)Lnet/minecraft/world/effect/MobEffect;",
            remap = true
        )
    )
    private MobEffect vampirismAdditions$replaceSanguinareAttributes(
            SanguinareEffect self,
            Attribute attribute,
            String uuid,
            double amount,
            AttributeModifier.Operation operation) {
        self.addAttributeModifier(Attributes.MOVEMENT_SPEED, "91AEAA56-376B-4498-935B-2F7F68070636", -0.15D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        return self.addAttributeModifier(Attributes.ATTACK_DAMAGE, uuid, -4.0D, AttributeModifier.Operation.ADDITION);
    }
}
