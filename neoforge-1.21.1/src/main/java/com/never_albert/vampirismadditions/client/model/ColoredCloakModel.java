package com.never_albert.vampirismadditions.client.model;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Exact backport of Vampirism 26.x 32x32 CloakModel for all 16 colored vampire cloaks (NeoForge 1.21.1).
 */
public class ColoredCloakModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "colored_cloak"),
        "main"
    );

    private static final String CLOAK = "cloak";
    private static ColoredCloakModel instance;

    private final ModelPart cloak;

    public ColoredCloakModel(ModelPart root) {
        super(root);
        ModelPart jacket = root.getChild("body").getChild("jacket");
        this.cloak = jacket.getChild(CLOAK);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition jacket = body.addOrReplaceChild("jacket", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        jacket.addOrReplaceChild(
            "holder",
            CubeListBuilder.create().texOffs(1, 0).addBox(-5.0F, -1.0F, -0.02F, 10.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 3.1416F, 0.0F)
        );
        jacket.addOrReplaceChild(
            CLOAK,
            CubeListBuilder.create().texOffs(0, 3).addBox(-5.0F, -0.02F, -1.0F, 10.0F, 16.0F, 1.0F, new CubeDeformation(0.0F)),
            PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.0F, 3.1416F, 0.0F)
        );
        PartDefinition rightArm = partdefinition.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("right_sleeve", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftArm = partdefinition.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("left_sleeve", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rightLeg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("right_pants", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftLeg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("left_pants", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @SuppressWarnings("unchecked")
    public static ColoredCloakModel getAdjustedInstance(HumanoidModel<?> original, LivingEntity entity) {
        if (instance == null) {
            instance = new ColoredCloakModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER_LOCATION));
        }
        ((HumanoidModel<LivingEntity>) original).copyPropertiesTo(instance);
        instance.body.copyFrom(original.body);
        instance.updateCloakAnimation(entity);
        return instance;
    }

    private void updateCloakAnimation(LivingEntity entity) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float capeLean = 0.0F;
        float capeFlap = 0.0F;

        if (entity instanceof AbstractClientPlayer player) {
            double d0 = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX());
            double d1 = Mth.lerp(partialTick, player.yCloakO, player.yCloak) - Mth.lerp(partialTick, player.yo, player.getY());
            double d2 = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
            float bodyRot = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            double sin = Mth.sin(bodyRot * ((float) Math.PI / 180.0F));
            double cos = -Mth.cos(bodyRot * ((float) Math.PI / 180.0F));
            float lift = Mth.clamp((float) d1 * 10.0F, -6.0F, 32.0F);
            capeLean = Mth.clamp((float) (d0 * sin + d2 * cos) * 100.0F, 0.0F, 150.0F);
            float bob = Mth.lerp(partialTick, player.oBob, player.bob);
            float walkDist = Mth.lerp(partialTick, player.walkDistO, player.walkDist);
            lift += Mth.sin(walkDist * 6.0F) * 32.0F * bob;
            if (player.isCrouching()) {
                lift += 25.0F;
            }
            capeFlap = lift * 0.5F;
        } else if (entity != null) {
            float speed = entity.walkAnimation.speed(partialTick);
            float pos = entity.walkAnimation.position(partialTick);
            capeLean = Math.abs(Mth.cos(pos * 0.6662F)) * 45.0F * speed;
            if (entity.isCrouching()) {
                capeFlap = 15.0F;
            }
        }

        float angleDeg = Math.max(4.0F + capeLean / 3.0F + capeFlap, 1.0F);
        this.cloak.xRot = -angleDeg * ((float) Math.PI / 180.0F);
    }
}
