package com.never_albert.vampirismadditions.client.wings;

import com.never_albert.vampirismadditions.capability.BatWingsData;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * Custom 3D gothic vampire wings model (authored in Blockbench) with articulated idle, grow, shrink, and flap animations.
 */
public class DraculaWingsModel extends HierarchicalModel<AbstractClientPlayer> {
    private static final float GROW_SECONDS = BatWingsData.GROW_SECONDS;

    private final ModelPart root;
    private final ModelPart wings;
    private final ModelPart leftWing;
    private final ModelPart outerLeftWing;
    private final ModelPart rightWing;
    private final ModelPart outerRightWing;

    public DraculaWingsModel(ModelPart root) {
        this.root = root;
        this.wings = root.getChild("wings");
        this.leftWing = this.wings.getChild("left_wing");
        this.outerLeftWing = this.leftWing.getChild("outer_left_wing");
        this.rightWing = this.wings.getChild("right_wing");
        this.outerRightWing = this.rightWing.getChild("outer_right_wing");
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition wings = partdefinition.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.offset(0.0F, 18.0F, 0.0F));

        PartDefinition leftWing = wings.addOrReplaceChild("left_wing",
            CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -8.0F, 0.0F, 12.0F, 20.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(2.0F, -4.0F, 0.5F, 0.0F, -0.3142F, 0.0F));

        leftWing.addOrReplaceChild("left_rib_2_r1",
            CubeListBuilder.create().texOffs(0, 100).addBox(-16.8048F, -0.55F, -0.55F, 16.8048F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(7.8F, -5.8F, 0.0F, 0.0F, 0.0F, -1.5946F));

        leftWing.addOrReplaceChild("left_rib_1_r1",
            CubeListBuilder.create().texOffs(0, 94).addBox(-15.6115F, -0.55F, -0.55F, 15.6115F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(3.8F, -6.4F, 0.0F, 0.0F, 0.0F, -1.5324F));

        leftWing.addOrReplaceChild("left_inner_horn_r1",
            CubeListBuilder.create().texOffs(56, 80).addBox(-3.1305F, -0.75F, -0.65F, 3.1305F, 1.5F, 1.3F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(3.8F, -7.4F, 0.0F, 0.0F, 0.0F, 0.4636F));

        leftWing.addOrReplaceChild("left_upper_bridge_r1",
            CubeListBuilder.create().texOffs(0, 86).addBox(-8.0081F, -0.9F, -0.8F, 8.0081F, 1.8F, 1.6F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(3.8F, -7.2F, 0.0F, 0.0F, 0.0F, -2.8633F));

        leftWing.addOrReplaceChild("left_inner_rise_r1",
            CubeListBuilder.create().texOffs(0, 80).addBox(-8.1413F, -0.9F, -0.8F, 8.1413F, 1.8F, 1.6F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0564F));

        PartDefinition outerLeftWing = leftWing.addOrReplaceChild("outer_left_wing",
            CubeListBuilder.create().texOffs(28, 0).addBox(0.0F, -2.0F, 0.0F, 11.0F, 22.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(11.5F, -5.0F, 0.0F, 0.0F, 0.2443F, 0.0F));

        outerLeftWing.addOrReplaceChild("left_rib_4_r1",
            CubeListBuilder.create().texOffs(0, 122).addBox(-16.6904F, -0.55F, -0.55F, 16.6904F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(3.0F, 1.4F, 0.0F, 0.0F, 0.0F, -1.7576F));

        outerLeftWing.addOrReplaceChild("left_rib_3_r1",
            CubeListBuilder.create().texOffs(0, 118).addBox(-16.9186F, -0.55F, -0.55F, 16.9186F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.6893F));

        outerLeftWing.addOrReplaceChild("left_outer_edge_r1",
            CubeListBuilder.create().texOffs(0, 112).addBox(-17.2026F, -0.75F, -0.7F, 17.2026F, 1.5F, 1.4F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(6.3F, 3.0F, 0.0F, 0.0F, 0.0F, -1.7876F));

        outerLeftWing.addOrReplaceChild("left_outer_arch_r1",
            CubeListBuilder.create().texOffs(0, 106).addBox(-6.9778F, -0.85F, -0.75F, 6.9778F, 1.7F, 1.5F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -2.6972F));

        outerLeftWing.addOrReplaceChild("left_outer_spur_r1",
            CubeListBuilder.create().texOffs(32, 80).addBox(-3.0017F, -0.75F, -0.7F, 3.0017F, 1.5F, 1.4F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, -0.2F, 0.0F, 0.0F, 0.0F, 2.0941F));

        PartDefinition rightWing = wings.addOrReplaceChild("right_wing",
            CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-11.5F, -8.0F, 0.0F, 12.0F, 20.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
            PartPose.offsetAndRotation(-2.0F, -4.0F, 0.5F, 0.0F, 0.3142F, 0.0F));

        rightWing.addOrReplaceChild("right_rib_2_r1",
            CubeListBuilder.create().texOffs(0, 100).addBox(-16.8048F, -0.55F, -0.55F, 16.8048F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(-7.8F, -5.8F, 0.0F, 0.0F, 0.0F, -1.547F));

        rightWing.addOrReplaceChild("right_rib_1_r1",
            CubeListBuilder.create().texOffs(0, 94).addBox(-15.6115F, -0.55F, -0.55F, 15.6115F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(-3.8F, -6.4F, 0.0F, 0.0F, 0.0F, -1.6092F));

        rightWing.addOrReplaceChild("right_inner_horn_r1",
            CubeListBuilder.create().texOffs(56, 80).addBox(-3.1305F, -0.75F, -0.65F, 3.1305F, 1.5F, 1.3F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(-3.8F, -7.4F, 0.0F, 0.0F, 0.0F, 2.6779F));

        rightWing.addOrReplaceChild("right_upper_bridge_r1",
            CubeListBuilder.create().texOffs(0, 86).addBox(-8.0081F, -0.9F, -0.8F, 8.0081F, 1.8F, 1.6F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(-3.8F, -7.2F, 0.0F, 0.0F, 0.0F, -0.2783F));

        rightWing.addOrReplaceChild("right_inner_rise_r1",
            CubeListBuilder.create().texOffs(0, 80).addBox(-8.1413F, -0.9F, -0.8F, 8.1413F, 1.8F, 1.6F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0852F));

        PartDefinition outerRightWing = rightWing.addOrReplaceChild("outer_right_wing",
            CubeListBuilder.create().texOffs(28, 0).mirror().addBox(-11.0F, -2.0F, 0.0F, 11.0F, 22.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
            PartPose.offsetAndRotation(-11.5F, -5.0F, 0.0F, 0.0F, -0.2443F, 0.0F));

        outerRightWing.addOrReplaceChild("right_rib_4_r1",
            CubeListBuilder.create().texOffs(0, 122).addBox(-16.6904F, -0.55F, -0.55F, 16.6904F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(-3.0F, 1.4F, 0.0F, 0.0F, 0.0F, -1.384F));

        outerRightWing.addOrReplaceChild("right_rib_3_r1",
            CubeListBuilder.create().texOffs(0, 118).addBox(-16.9186F, -0.55F, -0.55F, 16.9186F, 1.1F, 1.1F, new CubeDeformation(-0.1F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.4523F));

        outerRightWing.addOrReplaceChild("right_outer_edge_r1",
            CubeListBuilder.create().texOffs(0, 112).addBox(-17.2026F, -0.75F, -0.7F, 17.2026F, 1.5F, 1.4F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(-6.3F, 3.0F, 0.0F, 0.0F, 0.0F, -1.354F));

        outerRightWing.addOrReplaceChild("right_outer_arch_r1",
            CubeListBuilder.create().texOffs(0, 106).addBox(-6.9778F, -0.85F, -0.75F, 6.9778F, 1.7F, 1.5F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.4444F));

        outerRightWing.addOrReplaceChild("right_outer_spur_r1",
            CubeListBuilder.create().texOffs(32, 80).addBox(-3.0017F, -0.75F, -0.7F, 3.0017F, 1.5F, 1.4F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, -0.2F, 0.0F, 0.0F, 0.0F, 1.0475F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    public static LayerDefinition createClassicLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition wings = partdefinition.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.offset(0.0F, 15.0F, 0.0F));

        PartDefinition leftWing = wings.addOrReplaceChild("left_wing", CubeListBuilder.create()
            .texOffs(0, 23).mirror().addBox(0.0F, -9.0F, 0.0F, 18.0F, 18.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1745F, 0.0F));
        leftWing.addOrReplaceChild("outer_left_wing", CubeListBuilder.create()
            .texOffs(0, 0).mirror().addBox(0.0F, -9.0F, 0.0F, 16.0F, 18.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false),
            PartPose.offsetAndRotation(18.0F, 0.0F, 0.0F, 0.0F, 0.2094F, 0.0F));

        PartDefinition rightWing = wings.addOrReplaceChild("right_wing", CubeListBuilder.create()
            .texOffs(0, 23).addBox(-18.0F, -9.0F, 0.0F, 18.0F, 18.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1745F, 0.0F));
        rightWing.addOrReplaceChild("outer_right_wing", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-16.0F, -9.0F, 0.0F, 16.0F, 18.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(-18.0F, 0.0F, 0.0F, 0.0F, -0.2094F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // Use setupWingsAnim below
    }

    public void setupWingsAnim(BatWingsData data, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        switch (data.getWingsState()) {
            case OPENING -> this.animate(data.growAnimationState, GROW_ANIMATION, ageInTicks, BatWingsData.GROW_SPEED);
            case OPEN -> animateIdle(ageInTicks, limbSwing, limbSwingAmount, player.isCrouching(), player.isInWater(), player.hurtTime > 0, idleFadeIn(data, ageInTicks));
            case FLYING -> this.animate(data.flyAnimationState, SWING_ANIMATION, ageInTicks);
            case CLOSING -> this.animate(data.growAnimationState, SHRINK_ANIMATION, ageInTicks, BatWingsData.GROW_SPEED);
            case CLOSED -> {}
        }
    }

    private static float idleFadeIn(BatWingsData data, float ageInTicks) {
        if (!data.flyAnimationState.isStarted() || data.getFlyStartTick() == Integer.MIN_VALUE) return 1.0F;
        float x = Mth.clamp((ageInTicks - data.getFlyStartTick()) / 20.0F / 0.6F, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private void animateIdle(float ageInTicks, float walkPos, float walkSpeed, boolean crouching, boolean inWater, boolean hurt, float fadeIn) {
        float seconds = ageInTicks / 20.0F;
        float movement = Mth.clamp(walkSpeed, 0.0F, 1.0F);
        float calm = 1.0F - 0.8F * movement;
        float breathDepth = 0.75F + 0.25F * Mth.sin(seconds * Mth.TWO_PI / 17.0F);
        float breathAmp = calm * breathDepth * (inWater ? 0.5F : 1.0F);
        float step = Mth.cos(walkPos * 0.6662F);

        float rootRoll = (1.5F * Mth.sin(seconds * Mth.TWO_PI / 5.3F) + 0.8F * Mth.sin(seconds * Mth.TWO_PI / 11.9F)) * calm;
        this.wings.zRot += rootRoll * Mth.DEG_TO_RAD * fadeIn;
        this.wings.y += 0.6F * Math.abs(step) * movement * fadeIn;

        animateIdleSide(this.leftWing, this.outerLeftWing, 1.0F, 0.0F, seconds, movement, step, breathAmp, crouching, inWater, hurt, fadeIn);
        animateIdleSide(this.rightWing, this.outerRightWing, -1.0F, 0.35F, seconds, movement, -step, breathAmp, crouching, inWater, hurt, fadeIn);
    }

    private static void animateIdleSide(ModelPart inner, ModelPart outer, float side, float breathOffset,
                                        float seconds, float movement, float step, float breathAmp,
                                        boolean crouching, boolean inWater, boolean hurt, float fadeIn) {
        float period = inWater ? 7.5F : 5.0F;
        float phase = seconds * Mth.TWO_PI / period + breathOffset;
        float innerSpread = 5.0F * Mth.sin(phase) * breathAmp;
        float outerSpread = 12.0F * Mth.sin(phase - 0.9F) * breathAmp + 2.0F * Mth.sin(seconds * Mth.TWO_PI / 1.7F + side * 1.3F) * breathAmp;
        float lift = 3.0F * Mth.sin(phase - 0.45F) * breathAmp;

        innerSpread -= 22.0F * movement;
        outerSpread -= 30.0F * movement;
        lift -= 4.0F * movement;
        outerSpread += 6.0F * step * movement;
        lift += 4.0F * Math.max(0.0F, step) * movement;

        if (crouching) {
            innerSpread -= 12.0F;
            outerSpread -= 15.0F;
            lift -= 8.0F;
        }
        if (inWater) {
            innerSpread -= 25.0F;
            outerSpread -= 40.0F;
        }
        if (hurt) {
            innerSpread -= 8.0F;
            outerSpread -= 25.0F;
        }
        innerSpread = Math.min(innerSpread, 5.0F);

        float scale = side * Mth.DEG_TO_RAD * fadeIn;
        inner.yRot += innerSpread * scale;
        inner.zRot -= lift * scale;
        outer.yRot -= outerSpread * scale;
    }

    public static final AnimationDefinition SWING_ANIMATION = AnimationDefinition.Builder.withLength(4.0F).looping()
        .addAnimation("left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, -40.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("outer_left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 18.39F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 20.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, -24.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 18.39F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("outer_right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -18.47F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, -20.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 20.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, -18.47F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        )).build();

    public static final AnimationDefinition GROW_ANIMATION = AnimationDefinition.Builder.withLength(GROW_SECONDS)
        .addAnimation("wings", new AnimationChannel(AnimationChannel.Targets.SCALE,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.0833F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.16F, 0.16F, 0.16F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.1667F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.4F, 0.4F, 0.4F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.3333F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.8F, 0.8F, 0.8F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.4167F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.94F, 0.94F, 0.94F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.5F * GROW_SECONDS, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("outer_left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("outer_right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.25F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)
        )).build();

    public static final AnimationDefinition SHRINK_ANIMATION = AnimationDefinition.Builder.withLength(GROW_SECONDS)
        .addAnimation("wings", new AnimationChannel(AnimationChannel.Targets.SCALE,
            new Keyframe(0.5F * GROW_SECONDS, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.5833F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.94F, 0.94F, 0.94F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.6667F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.8F, 0.8F, 0.8F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.8333F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.2F, 0.2F, 0.2F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.9167F * GROW_SECONDS, KeyframeAnimations.scaleVec(0.06F, 0.06F, 0.06F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.scaleVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.75F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.75F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 75.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("outer_left_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.75F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        ))
        .addAnimation("outer_right_wing", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.0F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(0.75F * GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
            new Keyframe(GROW_SECONDS, KeyframeAnimations.degreeVec(0.0F, -125.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)
        )).build();
}
