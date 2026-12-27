package com.never_albert.vampirismadditions.client.model.dracula;

import com.mojang.blaze3d.vertex.PoseStack;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public class DraculaPhase3Model extends DraculaModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "dracula_phase3"), "main"
    );

    public DraculaPhase3Model(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.6109F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(120, 16).addBox(-1.0F, -5.0F, -0.5F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.1309F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 0).addBox(-4.0F, -6.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.3054F, 0.0F, 0.0F));
        PartDefinition wings = body.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.offset(0.0F, -13.0F, 4.0F));
        wings.addOrReplaceChild("wings_left", CubeListBuilder.create().texOffs(128, 31).mirror().addBox(3.2F, -6.0F, -0.5F, 64.0F, 30.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.258F, -0.5333F, -0.4824F));
        wings.addOrReplaceChild("wings_right", CubeListBuilder.create().texOffs(128, 1).addBox(-67.2F, -6.0F, -0.5F, 64.0F, 30.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.258F, 0.5333F, 0.4824F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 43).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.0F, -19.0F, 0.5F, -0.0349F, 0.0F, -0.0436F));
        left_arm.addOrReplaceChild("left_arm_cuff", CubeListBuilder.create().texOffs(80, 52).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(60, 43).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.0F, -19.0F, 0.5F, -0.0349F, 0.0F, 0.0436F));
        right_arm.addOrReplaceChild("right_arm_cuff", CubeListBuilder.create().texOffs(100, 52).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition shirt = body.addOrReplaceChild("shirt", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition shirt_top = shirt.addOrReplaceChild("shirt_top", CubeListBuilder.create().texOffs(90, 20).addBox(-6.0F, 0.0F, -2.27F, 12.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.0349F, 0.0F, 0.0F));
        shirt_top.addOrReplaceChild("shirt_top_extra", CubeListBuilder.create().texOffs(128, 96).addBox(-6.0F, 0.0F, -2.27F, 12.0F, 8.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition shirt_right = shirt.addOrReplaceChild("shirt_right", CubeListBuilder.create().texOffs(104, 34).addBox(-6.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, -0.0175F));
        shirt_right.addOrReplaceChild("shirt_right_extra", CubeListBuilder.create().texOffs(152, 110).addBox(-6.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition shirt_left = shirt.addOrReplaceChild("shirt_left", CubeListBuilder.create().texOffs(80, 34).addBox(0.0F, 7.0F, -2.51F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, 0.0175F));
        shirt_left.addOrReplaceChild("shirt_left_extra", CubeListBuilder.create().texOffs(128, 110).addBox(0.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 77).addBox(0.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -0.0017F, -0.0436F));
        partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(56, 77).addBox(-6.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, 0.0017F, 0.0436F));

        return LayerDefinition.create(meshdefinition, 256, 256);
    }

    @Override
    public void setupAnim(DraculaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if (entity.isTransforming()) {
            this.animate(entity.getTransformationAnimationState(), DraculaAnimations.Phase3.TRANSFORMATION, ageInTicks);
            return;
        }
        this.animateWalk(DraculaAnimations.Phase3.WALK, limbSwing, limbSwingAmount, 1.0F, 1.0F);
        this.animateLooping(DraculaAnimations.Phase3.IDLE, ageInTicks, 1.0F);

        AnimationDefinition anim = switch (entity.getAttackAnimationType()) {
            case ATTACK_1 -> DraculaAnimations.Phase3.ATTACK_1;
            case ATTACK_2 -> DraculaAnimations.Phase3.ATTACK_2;
            case BLOOD_SIPHON -> DraculaAnimations.Phase3.BLOOD_SIPHON;
            default -> null;
        };
        if (anim != null) {
            this.animate(entity.getAttackAnimationState(), anim, ageInTicks);
        }
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
        this.root().translateAndRotate(poseStack);
    }

    @Override
    public boolean hasArms() {
        return true;
    }
}
