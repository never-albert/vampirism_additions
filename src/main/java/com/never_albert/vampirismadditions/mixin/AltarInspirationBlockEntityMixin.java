package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.event.DevBackportEvents;
import de.teamlapen.vampirism.blockentity.AltarInspirationBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Grants the "Baptism of Blood" advancement when a vampire performs an Altar of Inspiration ritual (Forge 1.20.1).
 */
@Mixin(value = AltarInspirationBlockEntity.class, remap = false)
public abstract class AltarInspirationBlockEntityMixin {
    @Inject(method = "startRitual(Lnet/minecraft/world/entity/player/Player;)V", at = @At("TAIL"))
    private void vampirismAdditions$grantBaptismAdvancement(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp) {
            DevBackportEvents.grantAdvancement(sp, "vampire/baptism_of_blood");
        }
    }
}
