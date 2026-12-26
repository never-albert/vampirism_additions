package com.never_albert.vampirismadditions.client.dracula;

import com.mojang.blaze3d.vertex.PoseStack;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.DraculaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DraculaRenderer extends MobRenderer<DraculaEntity, DraculaBossModel> {
    private static final ResourceLocation TEX_PHASE_1 = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase1.png");
    private static final ResourceLocation TEX_PHASE_2 = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase2.png");
    private static final ResourceLocation TEX_PHASE_3 = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "textures/entity/dracula/phase3.png");

    private final DraculaBossModel phase1Model;
    private final DraculaBossModel phase2Model;
    private final DraculaBossModel phase3Model;

    public DraculaRenderer(EntityRendererProvider.Context context) {
        super(context, new DraculaBossModel(DraculaBossModel.createPhase1Layer().bakeRoot()), 0.7F);
        this.phase1Model = this.model;
        this.phase2Model = new DraculaBossModel(DraculaBossModel.createPhase2Layer().bakeRoot());
        this.phase3Model = new DraculaBossModel(DraculaBossModel.createPhase3Layer().bakeRoot());
    }

    @Override
    public void render(DraculaEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.model = switch (entity.getPhase()) {
            case 2 -> this.phase2Model;
            case 3 -> this.phase3Model;
            default -> this.phase1Model;
        };
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DraculaEntity entity) {
        return switch (entity.getPhase()) {
            case 2 -> TEX_PHASE_2;
            case 3 -> TEX_PHASE_3;
            default -> TEX_PHASE_1;
        };
    }
}
