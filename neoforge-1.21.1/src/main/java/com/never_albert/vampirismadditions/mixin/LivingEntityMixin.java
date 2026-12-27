package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
    @Unique
    private boolean vampirismAdditions$wasFallFlying;

    protected LivingEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "updateFallFlying", at = @At("HEAD"))
    private void vampirismAdditions$captureFallFlying(CallbackInfo ci) {
        this.vampirismAdditions$wasFallFlying = this.getSharedFlag(7);
    }

    @Inject(method = "updateFallFlying", at = @At("TAIL"))
    private void vampirismAdditions$keepWingsGliding(CallbackInfo ci) {
        if ((Object) this instanceof Player player
            && player.isAlive()
            && !player.onGround()
            && !player.isPassenger()
            && !player.isInWater()
            && !player.isSpectator()
            && !player.getAbilities().flying
            && !player.onClimbable()
            && !player.hasEffect(MobEffects.LEVITATION)
            && BatWingsData.hasSkill(player)
            && !ModAttachments.getBatWings(player).getWingStyle().isWingsReborn()
            && ModAttachments.getBatWings(player).wingsFunctionalOpen()
            && (this.vampirismAdditions$wasFallFlying
                || (!player.horizontalCollision && player.fallDistance > 0.6F && player.getDeltaMovement().y < -0.15D))) {
            this.setSharedFlag(7, true);
        }
    }
}
