package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sets Pose.FALL_FLYING (compact 0.6x0.6 flying hitbox) during Wings Reborn flight, matching Wings' updatePlayerPose hook.
 */
@Mixin(Player.class)
public abstract class PlayerPoseMixin extends LivingEntity {
    protected PlayerPoseMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Inject(method = "updatePlayerPose", at = @At("TAIL"))
    private void vampirismAdditions$wingsRebornPose(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        BatWingsData data = ModAttachments.getBatWings(self);
        if (data.getWingStyle().isWingsReborn() && data.isWingsRebornFlying() && data.getTimeFlying() >= 4 && !self.isPassenger() && !self.isSleeping()) {
            this.setPose(Pose.FALL_FLYING);
        }
    }
}
