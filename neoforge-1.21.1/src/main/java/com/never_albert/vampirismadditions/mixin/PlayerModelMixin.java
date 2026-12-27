package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Port of Wings (Paul Fulham, MIT) flying limb pose (arms forward, head tilted, legs straight).
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin<T extends LivingEntity> extends HumanoidModel<T> {
    protected PlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void vampirismAdditions$wingsRebornPose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;
        BatWingsData data = ModAttachments.getBatWings(player);
        if (!data.getWingStyle().isWingsReborn()) return;
        float partial = ageInTicks - player.tickCount;
        float amt = data.getFlyingAmount(Mth.clamp(partial, 0.0F, 1.0F));
        if (amt <= 0.0F) return;

        this.head.xRot = Mth.DEG_TO_RAD * Mth.lerp(amt, headPitch, headPitch / 4.0F - 90.0F);
        this.leftArm.xRot = Mth.lerp(amt, this.leftArm.xRot, -3.2F);
        this.rightArm.xRot = Mth.lerp(amt, this.rightArm.xRot, -3.2F);
        this.leftLeg.xRot = Mth.lerp(amt, this.leftLeg.xRot, 0.0F);
        this.rightLeg.xRot = Mth.lerp(amt, this.rightLeg.xRot, 0.0F);
        this.hat.copyFrom(this.head);
    }
}
