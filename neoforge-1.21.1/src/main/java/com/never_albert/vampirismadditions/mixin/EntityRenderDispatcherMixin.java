package com.never_albert.vampirismadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.never_albert.vampirismadditions.client.renderer.DraculaMistRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the ground shadow under players while in Mist form (NeoForge 1.21.1).
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void va$hideMistShadow(PoseStack poseStack, MultiBufferSource buffer, Entity entity,
                                          float weight, float partialTicks, LevelReader level, float size,
                                          CallbackInfo ci) {
        if (entity instanceof Player player && DraculaMistRenderer.isPlayerMisting(player)) {
            ci.cancel();
        }
    }
}
