package com.never_albert.vampirismadditions.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.client.model.dracula.DraculaModel;
import com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase1Model;
import com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase2Model;
import com.never_albert.vampirismadditions.client.model.dracula.DraculaPhase3Model;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import com.never_albert.vampirismadditions.entity.dracula.DraculaState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

public class DraculaRenderer extends MobRenderer<DraculaEntity, DraculaModel> {
    private static final ResourceLocation TEXTURE_PHASE_1 =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase1.png");
    private static final ResourceLocation TEXTURE_PHASE_2 =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase2.png");
    private static final ResourceLocation TEXTURE_PHASE_3 =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase3.png");
    private static final ResourceLocation BEAM_TEX =
        ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private final DraculaModel phase1Model;
    private final DraculaModel phase2Model;
    private final DraculaModel phase3Model;

    public DraculaRenderer(EntityRendererProvider.Context context) {
        super(context, new DraculaPhase1Model(context.bakeLayer(DraculaPhase1Model.LAYER_LOCATION)), 0.5F);
        this.phase1Model = this.model;
        this.phase2Model = new DraculaPhase2Model(context.bakeLayer(DraculaPhase2Model.LAYER_LOCATION));
        this.phase3Model = new DraculaPhase3Model(context.bakeLayer(DraculaPhase3Model.LAYER_LOCATION));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, DraculaEntity entity,
                               float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                if (this.getParentModel().hasArms()) {
                    super.render(poseStack, buffer, packedLight, entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
    }

    @Override
    public void render(DraculaEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.getState() == DraculaState.MIST) {
            DraculaMistRenderer.submitMistCloud(entity, partialTicks, poseStack);
            return;
        }
        this.model = switch (entity.getStage()) {
            case PHASE_2 -> this.phase2Model;
            case PHASE_3 -> this.phase3Model;
            default -> this.phase1Model;
        };
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        List<Integer> siphonTargets = entity.getSiphonTargets();
        if (!siphonTargets.isEmpty()) {
            renderSiphonBeams(entity, siphonTargets, partialTicks, poseStack, buffer);
        }
    }

    private void renderSiphonBeams(DraculaEntity dracula, List<Integer> targetIds, float partialTicks, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(BEAM_TEX));
        Matrix4f matrix = poseStack.last().pose();
        Vec3 draculaPos = dracula.getPosition(partialTicks);
        Vec3 origin = new Vec3(0.0, 2.4, 0.0);
        float pulse = 0.65F + 0.35F * Mth.sin((dracula.tickCount + partialTicks) * 0.4F);
        int alpha = (int) (200 * pulse);

        for (int id : targetIds) {
            Entity target = dracula.level().getEntity(id);
            if (target == null || !target.isAlive()) continue;
            Vec3 targetOffset = target.getPosition(partialTicks).add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(draculaPos);
            Vec3 delta = targetOffset.subtract(origin);
            float length = (float) delta.length();
            if (length < 0.1F) continue;
            Vec3 dir = delta.scale(1.0 / length);
            Vec3 side = dir.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = dir.cross(side).normalize();
            float width = 0.14F;
            addRibbon(consumer, matrix, poseStack.last(), origin, targetOffset, side.scale(width), length, 165, 8, 20, alpha);
            addRibbon(consumer, matrix, poseStack.last(), origin, targetOffset, up.scale(width), length, 165, 8, 20, alpha);
        }
    }

    private static void addRibbon(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose, Vec3 from, Vec3 to, Vec3 half, float length, int r, int g, int b, int a) {
        int light = 15728880;
        consumer.vertex(matrix, (float) (from.x - half.x), (float) (from.y - half.y), (float) (from.z - half.z))
            .color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
        consumer.vertex(matrix, (float) (from.x + half.x), (float) (from.y + half.y), (float) (from.z + half.z))
            .color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
        consumer.vertex(matrix, (float) (to.x + half.x), (float) (to.y + half.y), (float) (to.z + half.z))
            .color(r, g, b, a).uv(1, length).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
        consumer.vertex(matrix, (float) (to.x - half.x), (float) (to.y - half.y), (float) (to.z - half.z))
            .color(r, g, b, a).uv(0, length).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    @Override
    protected void scale(DraculaEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.62F, 0.62F, 0.62F);
    }

    @Override
    public ResourceLocation getTextureLocation(DraculaEntity entity) {
        return switch (entity.getStage()) {
            case PHASE_2 -> TEXTURE_PHASE_2;
            case PHASE_3 -> TEXTURE_PHASE_3;
            default -> TEXTURE_PHASE_1;
        };
    }
}
