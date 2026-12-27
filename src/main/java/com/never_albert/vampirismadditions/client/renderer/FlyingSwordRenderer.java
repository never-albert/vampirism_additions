package com.never_albert.vampirismadditions.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.dracula.FlyingSwordEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class FlyingSwordRenderer extends EntityRenderer<FlyingSwordEntity> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/flying_sword.png");

    public FlyingSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlyingSwordEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getViewYRot(partialTick)));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getViewXRot(partialTick)));

        VertexConsumer vertexBuilder = buffer.getBuffer(RenderType.entityCutout(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix4f = pose.pose();
        float size = 1.0F;
        int light = 15728880;

        vertex0(vertexBuilder, matrix4f, pose, light, 0.01F, -size, -size, 1, 1, 1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, 0.01F, -size, size, 0, 1, 1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, 0.01F, size, size, 0, 0, 1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, 0.01F, size, -size, 1, 0, 1, 0, 0);

        vertex0(vertexBuilder, matrix4f, pose, light, -0.01F, -size, size, 0, 1, -1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, -0.01F, -size, -size, 1, 1, -1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, -0.01F, size, -size, 1, 0, -1, 0, 0);
        vertex0(vertexBuilder, matrix4f, pose, light, -0.01F, size, size, 0, 0, -1, 0, 0);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void vertex0(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose, int light,
                                float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        consumer.vertex(matrix, x, y, z)
            .color(255, 255, 255, 255)
            .uv(u, v)
            .overlayCoords(OverlayTexture.NO_OVERLAY)
            .uv2(light)
            .normal(pose.normal(), nx, ny, nz)
            .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingSwordEntity entity) {
        return TEXTURE;
    }
}
