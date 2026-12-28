package com.never_albert.vampirismadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Port of Wings (Paul Fulham, MIT) horizontal flying body rotation and banking roll.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$renderMistForm(AbstractClientPlayer player, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        if (DraculaMistRenderer.isPlayerMisting(player)) {
            DraculaMistRenderer.submitMistCloud(player, partialTick, poseStack);
            ci.cancel();
        }
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
    private void vampirismAdditions$wingsRebornRotations(AbstractClientPlayer player, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo ci) {
        BatWingsData data = ModAttachments.getBatWings(player);
        if (!data.getWingStyle().isWingsReborn()) return;
        float amt = data.getFlyingAmount(partialTick);
        if (amt <= 0.0F) return;

        float roll = Mth.rotLerp(partialTick, player.yBodyRotO - player.yRotO, player.yBodyRot - player.getYRot());
        float pitch = -Mth.rotLerp(partialTick, player.xRotO, player.getXRot()) - 90.0F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.rotLerp(amt, 0.0F, roll)));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(amt, 0.0F, pitch)));
        float ease = amt * amt * (3.0F - 2.0F * amt);
        poseStack.translate(0.0D, -1.2D * ease, 0.0D);
    }
}
