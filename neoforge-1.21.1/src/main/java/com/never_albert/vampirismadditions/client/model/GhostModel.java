package com.never_albert.vampirismadditions.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.GhostEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class GhostModel extends EntityModel<GhostEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "ghost"), "main"
    );

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart tailUpper;
    private final ModelPart tailLower;

    public GhostModel(ModelPart root) {
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.tailUpper = this.body.getChild("tail_upper");
        this.tailLower = this.tailUpper.getChild("tail_lower");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(29, 18).addBox(-3.5F, -8.0F, -2.0F, 7.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
            .texOffs(0, 70).addBox(-4.5F, -8.2F, -3.0F, 9.0F, 3.7F, 6.0F, new CubeDeformation(0.0F))
            .texOffs(0, 109).addBox(-3.8F, -5.0F, -2.6F, 7.6F, 5.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offset(0.0F, 10.0F, 0.0F));

        body.addOrReplaceChild("cloak_back_left_r1", CubeListBuilder.create().texOffs(0, 81).addBox(-1.3F, -0.5F, -0.4F, 2.6F, 8.0F, 1.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.5F, -5.0F, 2.2F, -0.2443F, 0.0F, 0.1396F));
        body.addOrReplaceChild("cloak_back_right_r1", CubeListBuilder.create().texOffs(52, 70).addBox(-1.3F, -0.5F, -0.4F, 2.6F, 8.0F, 1.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.5F, -5.0F, 2.2F, -0.2443F, 0.0F, -0.1396F));
        body.addOrReplaceChild("cloak_back_main_r1", CubeListBuilder.create().texOffs(31, 70).addBox(-4.0F, -0.5F, -0.4F, 8.0F, 8.0F, 1.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 2.2F, -0.1745F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left_r1", CubeListBuilder.create().texOffs(34, 92).addBox(-0.8F, -2.8F, -2.0F, 1.3F, 3.3F, 3.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, -8.0F, 1.0F, 0.0F, 0.3142F, -0.2793F));
        body.addOrReplaceChild("collar_right_r1", CubeListBuilder.create().texOffs(21, 92).addBox(-0.5F, -2.8F, -2.0F, 1.3F, 3.3F, 3.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, -8.0F, 1.0F, 0.0F, -0.3142F, 0.2793F));
        body.addOrReplaceChild("collar_back_r1", CubeListBuilder.create().texOffs(39, 101).addBox(-4.5F, -3.5F, -0.5F, 9.0F, 4.0F, 1.5F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -8.0F, 2.5F, 0.3142F, 0.0F, 0.0F));
        body.addOrReplaceChild("shoulder_left_r1", CubeListBuilder.create().texOffs(21, 46).addBox(-1.0F, -1.2F, -3.2F, 3.0F, 3.2F, 6.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.5F, -7.0F, 0.0F, 0.0F, 0.0F, 0.2443F));
        body.addOrReplaceChild("shoulder_right_r1", CubeListBuilder.create().texOffs(0, 46).addBox(-2.0F, -1.2F, -3.2F, 3.0F, 3.2F, 6.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.5F, -7.0F, 0.0F, 0.0F, 0.0F, -0.2443F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 18).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
            .texOffs(26, 33).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.0F))
            .texOffs(0, 0).addBox(-4.7F, -7.0F, -4.2F, 1.5F, 7.5F, 8.4F, new CubeDeformation(0.05F))
            .texOffs(23, 0).addBox(3.2F, -7.0F, -4.2F, 1.5F, 7.5F, 8.4F, new CubeDeformation(0.05F))
            .texOffs(19, 58).addBox(-4.2F, -7.0F, 3.2F, 8.4F, 7.5F, 1.5F, new CubeDeformation(0.1F)),
            PartPose.offset(0.0F, -8.0F, 0.0F));

        head.addOrReplaceChild("hood_peak_2_r1", CubeListBuilder.create().texOffs(0, 101).addBox(-1.8F, -0.5F, -0.2F, 3.6F, 2.5F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.5F, 7.0F, 0.6632F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_peak_1_r1", CubeListBuilder.create().texOffs(0, 92).addBox(-3.0F, -1.5F, -0.5F, 6.0F, 3.5F, 3.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 4.5F, 0.4189F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_brow_r1", CubeListBuilder.create().texOffs(28, 109).addBox(-4.5F, -0.5F, -1.2F, 9.0F, 2.0F, 1.7F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -6.5F, -4.0F, -0.2094F, 0.0F, 0.0F));

        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 33).addBox(-1.2F, -0.7F, -1.5F, 2.4F, 8.7F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -6.5F, 0.0F, -0.4887F, 0.0F, 0.1745F));
        rightArm.addOrReplaceChild("right_claw_2_r1", CubeListBuilder.create().texOffs(56, 109).addBox(-0.5F, -0.3F, -0.7F, 0.9F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, 8.0F, -0.5F, 0.2443F, 0.0F, 0.0F));
        rightArm.addOrReplaceChild("right_claw_1_r1", CubeListBuilder.create().texOffs(51, 109).addBox(-0.4F, -0.3F, -0.6F, 0.9F, 2.8F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, 8.0F, -0.8F, 0.3142F, 0.0F, 0.0F));
        rightArm.addOrReplaceChild("right_sleeve_tatter_r1", CubeListBuilder.create().texOffs(17, 101).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.5F, -0.2793F, 0.0F, 0.1396F));
        rightArm.addOrReplaceChild("right_sleeve_drape_r1", CubeListBuilder.create().texOffs(42, 46).addBox(-1.6F, -1.5F, -2.0F, 3.1F, 6.0F, 4.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, -0.1745F, 0.0F, 0.1047F));

        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(13, 33).addBox(-1.2F, -0.7F, -1.5F, 2.4F, 8.7F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -6.5F, 0.0F, -0.4887F, 0.0F, -0.1745F));
        leftArm.addOrReplaceChild("left_claw_2_r1", CubeListBuilder.create().texOffs(5, 116).addBox(-0.4F, -0.3F, -0.7F, 0.9F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, 8.0F, -0.5F, 0.2443F, 0.0F, 0.0F));
        leftArm.addOrReplaceChild("left_claw_1_r1", CubeListBuilder.create().texOffs(0, 116).addBox(-0.5F, -0.3F, -0.6F, 0.9F, 2.8F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, 8.0F, -0.8F, 0.3142F, 0.0F, 0.0F));
        leftArm.addOrReplaceChild("left_sleeve_tatter_r1", CubeListBuilder.create().texOffs(28, 101).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 6.5F, 0.5F, -0.2793F, 0.0F, -0.1396F));
        leftArm.addOrReplaceChild("left_sleeve_drape_r1", CubeListBuilder.create().texOffs(0, 58).addBox(-1.5F, -1.5F, -2.0F, 3.1F, 6.0F, 4.2F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, -0.1745F, 0.0F, -0.1047F));

        PartDefinition tailUpper = body.addOrReplaceChild("tail_upper", CubeListBuilder.create().texOffs(11, 81).addBox(-2.8F, -0.5F, -1.6F, 5.6F, 6.0F, 3.4F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.2094F, 0.0F, 0.0F));
        tailUpper.addOrReplaceChild("tatter_front_right_r1", CubeListBuilder.create().texOffs(43, 81).addBox(-1.4F, -0.2F, -0.4F, 2.4F, 6.2F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 0.0F, -1.8F, 0.1396F, 0.0F, -0.1745F));
        tailUpper.addOrReplaceChild("tatter_front_left_r1", CubeListBuilder.create().texOffs(32, 81).addBox(-1.0F, -0.2F, -0.4F, 2.4F, 6.2F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 0.0F, -1.8F, 0.1396F, 0.0F, 0.1745F));

        PartDefinition tailLower = tailUpper.addOrReplaceChild("tail_lower", CubeListBuilder.create().texOffs(47, 92).addBox(-1.8F, -0.5F, -1.4F, 3.6F, 4.8F, 2.6F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.5F, 1.2F, 0.3142F, 0.0F, 0.0F));
        tailLower.addOrReplaceChild("tail_tip_r1", CubeListBuilder.create().texOffs(19, 109).addBox(-1.0F, -0.3F, -0.9F, 2.0F, 3.3F, 1.8F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.3F, 0.3142F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 128);
    }

    @Override
    public void setupAnim(GhostEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        float bob = Mth.sin(ageInTicks * 0.12F) * 1.5F;
        this.body.y = 10.0F + bob;
        this.body.xRot = entity.isAggressive() ? 0.18F : 0.06F;

        float armBaseX = entity.isAggressive() ? -1.15F : -0.55F;
        float armSway = Mth.sin(ageInTicks * 0.1F) * 0.14F;
        this.rightArm.xRot = armBaseX + armSway;
        this.leftArm.xRot = armBaseX - armSway;
        this.rightArm.zRot = 0.18F + Mth.cos(ageInTicks * 0.09F) * 0.08F;
        this.leftArm.zRot = -0.18F - Mth.cos(ageInTicks * 0.09F) * 0.08F;

        this.tailUpper.xRot = 0.22F + Mth.sin(ageInTicks * 0.15F) * 0.16F;
        this.tailLower.xRot = 0.30F + Mth.sin(ageInTicks * 0.15F - 0.8F) * 0.22F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        int a = (int) (FastColor.ARGB32.alpha(color) * 0.78F);
        int ghostly = FastColor.ARGB32.color(a, FastColor.ARGB32.red(color), FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color));
        this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, ghostly);
    }
}
