package com.never_albert.vampirismadditions.client.dracula;

import com.never_albert.vampirismadditions.entity.DraculaEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Port of Vampirism 2.0.0 DraculaPhase1Model, DraculaPhase2Model, and DraculaPhase3Model.
 */
public class DraculaBossModel extends HierarchicalModel<DraculaEntity> {
    private final ModelPart root;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart wingsLeft;
    private final ModelPart wingsRight;

    public DraculaBossModel(ModelPart root) {
        this.root = root;
        this.leftLeg = root.hasChild("left_leg") ? root.getChild("left_leg") : null;
        this.rightLeg = root.hasChild("right_leg") ? root.getChild("right_leg") : null;

        ModelPart armL = null, armR = null, wL = null, wR = null;
        if (root.hasChild("body")) {
            ModelPart body = root.getChild("body");
            if (body.hasChild("left_arm")) armL = body.getChild("left_arm");
            if (body.hasChild("right_arm")) armR = body.getChild("right_arm");
            if (body.hasChild("shirt")) {
                ModelPart shirt = body.getChild("shirt");
                if (shirt.hasChild("left_arm")) armL = shirt.getChild("left_arm");
                if (shirt.hasChild("right_arm")) armR = shirt.getChild("right_arm");
            }
            if (body.hasChild("wings")) {
                ModelPart wings = body.getChild("wings");
                if (wings.hasChild("wings_left")) wL = wings.getChild("wings_left");
                if (wings.hasChild("wings_right")) wR = wings.getChild("wings_right");
            }
        }
        this.leftArm = armL;
        this.rightArm = armR;
        this.wingsLeft = wL;
        this.wingsRight = wR;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(DraculaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if (this.leftLeg != null) {
            this.leftLeg.xRot += Mth.cos(limbSwing * 0.6662F) * 0.7F * limbSwingAmount;
        }
        if (this.rightLeg != null) {
            this.rightLeg.xRot += Mth.cos(limbSwing * 0.6662F + Mth.PI) * 0.7F * limbSwingAmount;
        }
        if (this.leftArm != null) {
            this.leftArm.xRot += Mth.cos(limbSwing * 0.6662F + Mth.PI) * 0.8F * limbSwingAmount;
        }
        if (this.rightArm != null) {
            this.rightArm.xRot += Mth.cos(limbSwing * 0.6662F) * 0.8F * limbSwingAmount;
        }
        if (this.wingsLeft != null && this.wingsRight != null) {
            float flap = Mth.sin(ageInTicks * 0.18F) * 0.28F;
            this.wingsLeft.yRot -= flap;
            this.wingsRight.yRot += flap;
        }
    }

    public static LayerDefinition createPhase1Layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, -1.0F, -0.0262F, 0.0F, 0.0F));
        PartDefinition upperBody = body.addOrReplaceChild("upper_body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -14.0F, 4.0F, -0.0524F, 0.0F, 0.0F));
        PartDefinition upperShirt = upperBody.addOrReplaceChild("upper_body_shirt", CubeListBuilder.create().texOffs(92, 26).addBox(-6.0F, -8.0F, -6.2F, 12.0F, 8.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.ZERO);
        upperShirt.addOrReplaceChild("upper_body_shirt_cloak", CubeListBuilder.create().texOffs(92, 58).addBox(-6.0F, -8.0F, -6.2F, 12.0F, 8.0F, 6.0F, new CubeDeformation(1.01F)), PartPose.ZERO);
        PartDefinition collar = upperBody.addOrReplaceChild("cloak_collar", CubeListBuilder.create().texOffs(66, 0).addBox(-7.0F, -8.0F, 0.0F, 14.0F, 10.0F, 0.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 1.0F, -0.1745F, 0.0F, 0.0F));
        collar.addOrReplaceChild("cloak_collar_right", CubeListBuilder.create().texOffs(80, 4).addBox(-7.0F, -8.0F, -8.0F, 0.0F, 10.0F, 8.0F), PartPose.ZERO);
        collar.addOrReplaceChild("cloak_collar_left", CubeListBuilder.create().texOffs(64, 4).addBox(7.0F, -8.0F, -8.0F, 0.0F, 10.0F, 8.0F), PartPose.ZERO);
        PartDefinition bowTie = upperBody.addOrReplaceChild("bow_tie", CubeListBuilder.create().texOffs(104, 16).addBox(-1.0F, -1.0F, -0.1266F, 2.0F, 2.0F, 0.0F), PartPose.offset(0.0F, -8.0F, -7.5F));
        bowTie.addOrReplaceChild("bow_tie_right_r1", CubeListBuilder.create().texOffs(108, 18).addBox(-0.442F, -1.0F, -0.0056F, 6.0F, 6.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.141F, 0.0849F, 0.3929F));
        bowTie.addOrReplaceChild("bow_tie_left_r1", CubeListBuilder.create().texOffs(96, 18).addBox(-5.558F, -1.0F, -0.0055F, 6.0F, 6.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.141F, -0.0849F, -0.3929F));
        PartDefinition neck = upperBody.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(120, 16).addBox(-1.0F, -5.0F, 0.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(0.0F, -9.0F, -6.0F, -0.1309F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, -5.0F, 1.0F, 0.1745F, 0.0F, 0.0F));
        PartDefinition lowerBody = body.addOrReplaceChild("lower_body", CubeListBuilder.create(), PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition lowerLeft = lowerBody.addOrReplaceChild("lower_body_left", CubeListBuilder.create(), PartPose.ZERO);
        lowerLeft.addOrReplaceChild("ShirtLeft_r1", CubeListBuilder.create().texOffs(80, 40).addBox(-0.3F, -12.0F, -2.31F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.9F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0175F));
        lowerLeft.addOrReplaceChild("lower_body_left_cloak", CubeListBuilder.create().texOffs(80, 72).addBox(0.0F, -12.01F, -2.31F, 6.0F, 12.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.ZERO);
        PartDefinition lowerRight = lowerBody.addOrReplaceChild("lower_body_right", CubeListBuilder.create(), PartPose.ZERO);
        lowerRight.addOrReplaceChild("ShirtRight_r1", CubeListBuilder.create().texOffs(104, 40).addBox(-5.7F, -12.0F, -2.3F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.9F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0175F));
        lowerRight.addOrReplaceChild("lower_body_right_cloak", CubeListBuilder.create().texOffs(104, 72).addBox(-6.0F, -12.01F, -2.3F, 6.0F, 12.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.ZERO);
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(40, 0).addBox(0.0F, -7.0F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -13.0F, -0.2F, 0.0436F, 0.0F, -0.0087F));
        leftLeg.addOrReplaceChild("left_leg_cloak_top_r1", CubeListBuilder.create().texOffs(32, 50).addBox(0.0F, 7.99F, -3.01F, 6.0F, 24.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0087F));
        leftLeg.addOrReplaceChild("left_leg_cloak_front", CubeListBuilder.create().texOffs(56, 102).addBox(-0.2F, -0.5F, -3.21F, 6.0F, 16.0F, 6.0F, new CubeDeformation(0.9F)), PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, -0.0436F, 0.0F, 0.0F));
        leftLeg.addOrReplaceChild("left_leg_cloak_side", CubeListBuilder.create().texOffs(32, 80).addBox(-0.2F, 0.54F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0873F, 0.0F, -0.096F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(40, 0).addBox(-6.0F, -7.0F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -13.0F, -0.2F, 0.0436F, 0.0F, 0.0087F));
        rightLeg.addOrReplaceChild("right_leg_cloak_top_r1", CubeListBuilder.create().texOffs(56, 50).addBox(-6.0F, 8.0F, -3.0F, 6.0F, 24.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, -0.0087F));
        rightLeg.addOrReplaceChild("right_leg_cloak_front_r1", CubeListBuilder.create().texOffs(32, 102).addBox(-5.8F, -0.5F, -3.2F, 6.0F, 16.0F, 6.0F, new CubeDeformation(0.9F)), PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, -0.0436F, 0.0F, 0.0F));
        rightLeg.addOrReplaceChild("right_leg_cloak_side", CubeListBuilder.create().texOffs(56, 80).addBox(-5.8F, 0.54F, -3.0F, 6.0F, 16.0F, 6.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0873F, 0.0F, 0.096F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition createPhase2Layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, -0.0262F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(120, 16).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.1309F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 0).addBox(-6.0F, -7.0F, -1.5F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(2.0F, -5.0F, -3.0F, 0.2618F, 0.0F, 0.0F));
        PartDefinition shirt = body.addOrReplaceChild("shirt", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0175F, 0.0F, 0.0F));
        PartDefinition leftArm = shirt.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 47).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(6.0F, -19.0F, 0.5F, 0.0F, 0.0F, -0.0436F));
        leftArm.addOrReplaceChild("left_arm_cuff", CubeListBuilder.create().texOffs(80, 56).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        PartDefinition rightArm = shirt.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(60, 47).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, -19.0F, 0.5F, 0.0F, 0.0F, 0.0436F));
        rightArm.addOrReplaceChild("right_arm_cuff", CubeListBuilder.create().texOffs(100, 56).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        PartDefinition shirtTop = shirt.addOrReplaceChild("shirt_top", CubeListBuilder.create().texOffs(92, 24).addBox(-6.0F, 0.0F, -2.27F, 12.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.0349F, 0.0F, 0.0F));
        PartDefinition bowTie = shirtTop.addOrReplaceChild("bow_tie", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -2.8382F));
        bowTie.addOrReplaceChild("bow_tie_center", CubeListBuilder.create().texOffs(106, 16).addBox(-1.0F, -1.0F, 0.2115F, 2.0F, 2.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.1571F, 0.0F, 0.0F));
        bowTie.addOrReplaceChild("bow_tie_right", CubeListBuilder.create().texOffs(108, 18).addBox(-0.5F, -1.0F, 0.3382F, 6.0F, 6.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.1396F, 0.0698F, 0.384F));
        bowTie.addOrReplaceChild("bow_tie_left", CubeListBuilder.create().texOffs(96, 18).addBox(-5.5F, -1.0F, 0.3382F, 6.0F, 6.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.1396F, -0.0698F, -0.384F));
        shirt.addOrReplaceChild("shirt_right", CubeListBuilder.create().texOffs(104, 38).addBox(-6.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, -0.0175F));
        shirt.addOrReplaceChild("shirt_left", CubeListBuilder.create().texOffs(80, 38).addBox(0.0F, 7.0F, -2.51F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, 0.0175F));
        PartDefinition collar = body.addOrReplaceChild("cloak_collar", CubeListBuilder.create().texOffs(68, 0).addBox(-6.0F, -9.0F, 1.0F, 12.0F, 10.0F, 0.0F, new CubeDeformation(0.003F)), PartPose.offsetAndRotation(0.0F, -19.0F, 4.0F, -0.1745F, 0.0F, 0.0F));
        collar.addOrReplaceChild("cloak_collar_right", CubeListBuilder.create().texOffs(80, 4).addBox(-6.0F, -9.0F, -7.0F, 0.0F, 10.0F, 8.0F, new CubeDeformation(0.003F)), PartPose.ZERO);
        collar.addOrReplaceChild("cloak_collar_left", CubeListBuilder.create().texOffs(64, 4).addBox(6.0F, -9.0F, -7.0F, 0.0F, 10.0F, 8.0F, new CubeDeformation(0.003F)), PartPose.ZERO);
        PartDefinition cloak = body.addOrReplaceChild("cloak", CubeListBuilder.create(), PartPose.offset(0.0F, -19.0F, 5.0F));
        cloak.addOrReplaceChild("cloak_center", CubeListBuilder.create().texOffs(128, 0).addBox(-8.0F, -1.0F, -1.0F, 16.0F, 62.0F, 0.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1047F, 0.0F, 0.0F));
        cloak.addOrReplaceChild("cloak_right", CubeListBuilder.create().texOffs(192, 50).addBox(-10.0F, 1.0F, -0.9F, 16.0F, 60.0F, 0.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1047F, 0.0349F, 0.2269F));
        cloak.addOrReplaceChild("cloak_left", CubeListBuilder.create().texOffs(160, 50).addBox(-6.0F, 1.0F, -0.9F, 16.0F, 60.0F, 0.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1047F, -0.0349F, -0.2269F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 81).addBox(0.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0436F, 0.0F, -0.0087F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(56, 81).addBox(-6.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0436F, 0.0F, 0.0087F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition createPhase3Layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.6109F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(120, 16).addBox(-1.0F, -5.0F, -0.5F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.1309F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 0).addBox(-4.0F, -6.5F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(1.0F)), PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.3054F, 0.0F, 0.0F));
        PartDefinition wings = body.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.offset(0.0F, -13.0F, 4.0F));
        wings.addOrReplaceChild("wings_left", CubeListBuilder.create().texOffs(128, 31).mirror().addBox(3.2F, -6.0F, -0.5F, 64.0F, 30.0F, 0.0F).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.258F, -0.5333F, -0.4824F));
        wings.addOrReplaceChild("wings_right", CubeListBuilder.create().texOffs(128, 1).addBox(-67.2F, -6.0F, -0.5F, 64.0F, 30.0F, 0.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.258F, 0.5333F, 0.4824F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 43).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(6.0F, -19.0F, 0.5F, -0.0349F, 0.0F, -0.0436F));
        leftArm.addOrReplaceChild("left_arm_cuff", CubeListBuilder.create().texOffs(80, 52).addBox(0.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(60, 43).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, -19.0F, 0.5F, -0.0349F, 0.0F, 0.0436F));
        rightArm.addOrReplaceChild("right_arm_cuff", CubeListBuilder.create().texOffs(100, 52).addBox(-4.0F, 0.0F, -2.77F, 4.0F, 28.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        PartDefinition shirt = body.addOrReplaceChild("shirt", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition shirtTop = shirt.addOrReplaceChild("shirt_top", CubeListBuilder.create().texOffs(90, 20).addBox(-6.0F, 0.0F, -2.27F, 12.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, -0.0349F, 0.0F, 0.0F));
        shirtTop.addOrReplaceChild("shirt_top_extra", CubeListBuilder.create().texOffs(128, 96).addBox(-6.0F, 0.0F, -2.27F, 12.0F, 8.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.ZERO);
        PartDefinition shirtRight = shirt.addOrReplaceChild("shirt_right", CubeListBuilder.create().texOffs(104, 34).addBox(-6.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, -0.0175F));
        shirtRight.addOrReplaceChild("shirt_right_extra", CubeListBuilder.create().texOffs(152, 110).addBox(-6.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.ZERO);
        PartDefinition shirtLeft = shirt.addOrReplaceChild("shirt_left", CubeListBuilder.create().texOffs(80, 34).addBox(0.0F, 7.0F, -2.51F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -19.0F, 0.0F, 0.0F, 0.0F, 0.0175F));
        shirtLeft.addOrReplaceChild("shirt_left_extra", CubeListBuilder.create().texOffs(128, 110).addBox(0.0F, 7.0F, -2.5F, 6.0F, 12.0F, 6.0F, new CubeDeformation(0.04F)), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(32, 77).addBox(0.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -0.0017F, -0.0436F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(56, 77).addBox(-6.0F, -0.2F, -3.0F, 6.0F, 44.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, 0.0017F, 0.0436F));

        return LayerDefinition.create(mesh, 256, 256);
    }
}
