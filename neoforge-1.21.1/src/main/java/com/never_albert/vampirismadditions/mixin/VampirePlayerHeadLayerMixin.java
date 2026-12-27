package com.never_albert.vampirismadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.never_albert.vampirismadditions.capability.FaceCustomizationData;
import com.never_albert.vampirismadditions.client.gui.appearance.VampireFaceOverlay;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.REFERENCE;
import de.teamlapen.vampirism.client.renderer.entity.layers.VampirePlayerHeadLayer;
import de.teamlapen.vampirism.config.VampirismConfig;
import de.teamlapen.vampirism.entity.player.VampirismPlayerAttributes;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = VampirePlayerHeadLayer.class, remap = false)
public abstract class VampirePlayerHeadLayerMixin<T extends Player, Q extends HumanoidModel<T>> extends RenderLayer<T, Q> {
    protected VampirePlayerHeadLayerMixin(RenderLayerParent<T, Q> renderer) {
        super(renderer);
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/player/Player;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$renderCustomFace(
        PoseStack poseStack, MultiBufferSource buffer, int packedLight, T player,
        float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch,
        CallbackInfo ci
    ) {
        FaceCustomizationData face = ModAttachments.getFaceCustomization(player);
        if (face.isDefault()) {
            return; // untouched default Vampirism rendering
        }
        ci.cancel();

        if (!VampirismConfig.CLIENT.renderVampireEyes.get() || !player.isAlive()) return;
        VampirismPlayerAttributes atts = VampirismPlayerAttributes.get(player);
        if (atts.vampireLevel <= 0 || atts.getVampSpecial().disguised || player.isInvisible()) return;

        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        ModelPart head = this.getParentModel().head;

        if (!face.isHideEyes()) {
            int eyeIdx = Math.max(0, Math.min(atts.getVampSpecial().eyeType, REFERENCE.EYE_TYPE_COUNT - 1));
            ResourceLocation eyeTex = ResourceLocation.fromNamespaceAndPath(REFERENCE.MODID, "textures/entity/vanilla/eyes" + eyeIdx + ".png");
            RenderType rt = atts.getVampSpecial().glowingEyes ? RenderType.eyes(eyeTex) : RenderType.entityCutoutNoCull(eyeTex);
            if (face.getEyePosition() < 0) {
                head.render(poseStack, buffer.getBuffer(rt), packedLight, overlay);
            } else {
                renderFeatureQuads(poseStack, buffer.getBuffer(rt), head, eyeTex, true, face.getEyePosition(), packedLight, overlay);
            }
        }

        if (!face.isHideFangs()) {
            int fangIdx = Math.max(0, Math.min(atts.getVampSpecial().fangType, REFERENCE.FANG_TYPE_COUNT - 1));
            ResourceLocation fangTex = ResourceLocation.fromNamespaceAndPath(REFERENCE.MODID, "textures/entity/vanilla/fangs" + fangIdx + ".png");
            RenderType rt = RenderType.entityCutoutNoCull(fangTex);
            if (face.getFangPosition() < 0) {
                head.render(poseStack, buffer.getBuffer(rt), packedLight, overlay);
            } else {
                renderFeatureQuads(poseStack, buffer.getBuffer(rt), head, fangTex, false, face.getFangPosition(), packedLight, overlay);
            }
        }
    }

    @Unique
    private static void renderFeatureQuads(
        PoseStack poseStack, VertexConsumer consumer, ModelPart head,
        ResourceLocation texture, boolean isEyes, int position, int packedLight, int overlay
    ) {
        List<VampireFaceOverlay.Sprite> sprites = VampireFaceOverlay.sprites(texture, isEyes, position);
        if (sprites == null || sprites.isEmpty()) return;

        poseStack.pushPose();
        head.translateAndRotate(poseStack);
        Matrix4f mat = poseStack.last().pose();
        float z = (-4.0F - 0.02F) / 16.0F; // front face of head slightly offset to prevent z-fighting
        float inv = 1.0F / VampireFaceOverlay.TEXTURE_SIZE;

        for (VampireFaceOverlay.Sprite sprite : sprites) {
            var src = sprite.source();
            float x0 = (-4.0F + sprite.x()) / 16.0F;
            float x1 = (-4.0F + sprite.x() + src.width()) / 16.0F;
            float y0 = (-8.0F + sprite.y()) / 16.0F;
            float y1 = (-8.0F + sprite.y() + src.height()) / 16.0F;

            float u0 = (VampireFaceOverlay.FACE_U + src.x()) * inv;
            float u1 = (VampireFaceOverlay.FACE_U + src.x() + src.width()) * inv;
            float v0 = (VampireFaceOverlay.FACE_V + src.y()) * inv;
            float v1 = (VampireFaceOverlay.FACE_V + src.y() + src.height()) * inv;

            consumer.addVertex(mat, x0, y0, z).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(packedLight).setNormal(0, 0, -1);
            consumer.addVertex(mat, x1, y0, z).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(packedLight).setNormal(0, 0, -1);
            consumer.addVertex(mat, x1, y1, z).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(packedLight).setNormal(0, 0, -1);
            consumer.addVertex(mat, x0, y1, z).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(packedLight).setNormal(0, 0, -1);
        }
        poseStack.popPose();
    }
}
