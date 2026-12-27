package com.never_albert.vampirismadditions.client.wings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Port of Wings (Paul Fulham, MIT License) Avian and Insectoid wing models and animations.
 */
public final class WingsRebornModel {
    private final ModelPart root;
    private final boolean insectoid;

    // Avian parts
    private final ModelPart coracoidLeft, coracoidRight;
    private final ModelPart humerusLeft, humerusRight;
    private final ModelPart ulnaLeft, ulnaRight;
    private final ModelPart carpalsLeft, carpalsRight;
    private final ModelPart feathersCoracoidLeft, feathersCoracoidRight;

    // Insectoid parts
    private final ModelPart wingLeft, wingRight;

    public WingsRebornModel(ModelPart root, boolean insectoid) {
        this.root = root;
        this.insectoid = insectoid;
        if (insectoid) {
            this.wingLeft = root.getChild("wing_left");
            this.wingRight = root.getChild("wing_right");
            this.coracoidLeft = this.coracoidRight = null;
            this.humerusLeft = this.humerusRight = null;
            this.ulnaLeft = this.ulnaRight = null;
            this.carpalsLeft = this.carpalsRight = null;
            this.feathersCoracoidLeft = this.feathersCoracoidRight = null;
        } else {
            this.wingLeft = this.wingRight = null;
            this.coracoidLeft = root.getChild("coracoid_left");
            this.coracoidRight = root.getChild("coracoid_right");
            this.feathersCoracoidLeft = this.coracoidLeft.getChild("feathers_coracoid_left");
            this.feathersCoracoidRight = this.coracoidRight.getChild("feathers_coracoid_right");
            this.humerusLeft = this.coracoidLeft.getChild("humerus_left");
            this.humerusRight = this.coracoidRight.getChild("humerus_right");
            this.ulnaLeft = this.humerusLeft.getChild("ulna_left");
            this.ulnaRight = this.humerusRight.getChild("ulna_right");
            this.carpalsLeft = this.ulnaLeft.getChild("carpals_left");
            this.carpalsRight = this.ulnaRight.getChild("carpals_right");
        }
    }

    public static LayerDefinition createAvianLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition coracoidLeft = root.addOrReplaceChild("coracoid_left",
            CubeListBuilder.create().texOffs(0, 28).addBox(0.0F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F),
            PartPose.offset(1.5F, 5.5F, 2.5F));
        coracoidLeft.addOrReplaceChild("feathers_coracoid_left",
            CubeListBuilder.create().texOffs(6, 40).addBox(0.0F, 0.0F, -1.0F, 6.0F, 8.0F, 0.0F),
            PartPose.offset(0.4F, 0.0F, 1.0F));
        PartDefinition humerusLeft = coracoidLeft.addOrReplaceChild("humerus_left",
            CubeListBuilder.create().texOffs(0, 0).addBox(-0.1F, -1.1F, -2.0F, 7.0F, 3.0F, 4.0F),
            PartPose.offset(4.7F, -0.6F, 0.1F));
        humerusLeft.addOrReplaceChild("feathers_tertiary_left",
            CubeListBuilder.create().texOffs(10, 14).addBox(0.0F, 0.0F, -0.5F, 10.0F, 14.0F, 0.0F),
            PartPose.offset(0.0F, 1.5F, 1.0F));
        PartDefinition ulnaLeft = humerusLeft.addOrReplaceChild("ulna_left",
            CubeListBuilder.create().texOffs(22, 0).addBox(0.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
            PartPose.offset(6.5F, 0.2F, 0.1F));
        ulnaLeft.addOrReplaceChild("feathers_secondary_left",
            CubeListBuilder.create().texOffs(31, 14).addBox(-2.0F, 0.0F, -0.5F, 11.0F, 12.0F, 0.0F),
            PartPose.offset(0.0F, 1.0F, 0.0F));
        PartDefinition carpalsLeft = ulnaLeft.addOrReplaceChild("carpals_left",
            CubeListBuilder.create().texOffs(46, 0).addBox(0.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
            PartPose.offset(8.5F, 0.0F, 0.0F));
        carpalsLeft.addOrReplaceChild("feathers_primary_left",
            CubeListBuilder.create().texOffs(53, 14).addBox(0.0F, -2.1F, -0.5F, 11.0F, 11.0F, 0.0F),
            PartPose.ZERO);

        PartDefinition coracoidRight = root.addOrReplaceChild("coracoid_right",
            CubeListBuilder.create().texOffs(0, 34).addBox(-5.0F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F),
            PartPose.offset(-1.5F, 5.5F, 2.5F));
        coracoidRight.addOrReplaceChild("feathers_coracoid_right",
            CubeListBuilder.create().texOffs(0, 40).addBox(-6.0F, 0.0F, -1.0F, 6.0F, 8.0F, 0.0F),
            PartPose.offset(-0.4F, 0.0F, 1.0F));
        PartDefinition humerusRight = coracoidRight.addOrReplaceChild("humerus_right",
            CubeListBuilder.create().texOffs(0, 7).addBox(-6.9F, -1.1F, -2.0F, 7.0F, 3.0F, 4.0F),
            PartPose.offset(-4.7F, -0.6F, 0.1F));
        humerusRight.addOrReplaceChild("feathers_tertiary_right",
            CubeListBuilder.create().texOffs(0, 14).addBox(-10.0F, 0.0F, -0.5F, 10.0F, 14.0F, 0.0F),
            PartPose.offset(0.0F, 1.5F, 1.0F));
        PartDefinition ulnaRight = humerusRight.addOrReplaceChild("ulna_right",
            CubeListBuilder.create().texOffs(22, 6).addBox(-9.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
            PartPose.offset(-6.5F, 0.2F, 0.1F));
        ulnaRight.addOrReplaceChild("feathers_secondary_right",
            CubeListBuilder.create().texOffs(20, 14).addBox(-9.0F, 0.0F, -0.5F, 11.0F, 12.0F, 0.0F),
            PartPose.offset(0.0F, 1.0F, 0.0F));
        PartDefinition carpalsRight = ulnaRight.addOrReplaceChild("carpals_right",
            CubeListBuilder.create().texOffs(46, 4).addBox(-5.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
            PartPose.offset(-8.5F, 0.0F, 0.0F));
        carpalsRight.addOrReplaceChild("feathers_primary_right",
            CubeListBuilder.create().texOffs(42, 14).addBox(-11.0F, -2.1F, -0.5F, 11.0F, 11.0F, 0.0F),
            PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public static LayerDefinition createInsectoidLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("wing_left",
            CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -8.0F, 0.0F, 19.0F, 24.0F, 0.0F),
            PartPose.offset(0.0F, 2.0F, 3.5F));
        root.addOrReplaceChild("wing_right",
            CubeListBuilder.create().texOffs(0, 24).addBox(-19.0F, -8.0F, 0.0F, 19.0F, 24.0F, 0.0F),
            PartPose.offset(0.0F, 2.0F, 3.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public void setupAnim(BatWingsData data, float ageInTicks, float partialTick) {
        float fly = data.getFlyingAmount(partialTick);
        if (this.insectoid) {
            float flutter = data.isWingsRebornFlying()
                ? Mth.sin(ageInTicks * 1.15F) * 32.0F
                : Mth.sin(ageInTicks * 0.12F) * 5.0F;
            float baseY = Mth.lerp(fly, -32.0F, -18.0F) + flutter;
            setSymAngles(this.wingLeft, this.wingRight, 0.0F, baseY, 0.0F);
        } else {
            float flap = Mth.sin(ageInTicks * 0.42F);
            float flapLag = Mth.sin(ageInTicks * 0.42F - 0.85F);
            float idleBreath = Mth.sin(ageInTicks * 0.09F) * 3.0F;

            // Blend between Wings RestPosition (idle) and full avian flap cycle (flying)
            float cY = Mth.lerp(fly, -23.5F + idleBreath, -12.0F + flap * 26.0F);
            float cZ = Mth.lerp(fly, -16.0F, -6.0F + flap * 22.0F);
            float hY = Mth.lerp(fly, 13.0F, 4.0F + flapLag * 14.0F);
            float hZ = Mth.lerp(fly, 29.0F, 8.0F + flapLag * 16.0F);
            float uY = Mth.lerp(fly, 12.0F, 4.0F + flapLag * 10.0F);
            float uZ = Mth.lerp(fly, -28.0F, -8.0F + flapLag * 12.0F);
            float kY = Mth.lerp(fly, 4.0F, 2.0F);
            float kZ = Mth.lerp(fly, 18.3F, 6.0F);

            setSymAngles(this.coracoidLeft, this.coracoidRight, 0.0F, cY, cZ);
            setSymAngles(this.humerusLeft, this.humerusRight, 0.0F, hY, hZ);
            setSymAngles(this.ulnaLeft, this.ulnaRight, 0.0F, uY, uZ);
            setSymAngles(this.carpalsLeft, this.carpalsRight, 0.0F, kY, kZ);
            setSymAngles(this.feathersCoracoidLeft, this.feathersCoracoidRight, 0.0F, 0.0F, 23.48F * (1.0F - fly * 0.5F));
        }
    }

    private static void setSymAngles(ModelPart left, ModelPart right, float xDeg, float yDeg, float zDeg) {
        float x = xDeg * Mth.DEG_TO_RAD;
        float y = yDeg * Mth.DEG_TO_RAD;
        float z = zDeg * Mth.DEG_TO_RAD;
        left.xRot = x;
        left.yRot = y;
        left.zRot = z;
        right.xRot = x;
        right.yRot = -y;
        right.zRot = -z;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
