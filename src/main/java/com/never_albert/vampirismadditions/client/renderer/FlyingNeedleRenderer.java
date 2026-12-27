package com.never_albert.vampirismadditions.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.client.model.dracula.FlyingNeedleModel;
import com.never_albert.vampirismadditions.entity.dracula.FlyingNeedleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class FlyingNeedleRenderer extends EntityRenderer<FlyingNeedleEntity> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/flying_needle/flying_needle.png");
    private final FlyingNeedleModel model;

    public FlyingNeedleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FlyingNeedleModel(context.bakeLayer(FlyingNeedleModel.LAYER_LOCATION));
    }

    @Override
    public void render(FlyingNeedleEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getViewXRot(partialTick)));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutout(TEXTURE));
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingNeedleEntity entity) {
        return TEXTURE;
    }
}
