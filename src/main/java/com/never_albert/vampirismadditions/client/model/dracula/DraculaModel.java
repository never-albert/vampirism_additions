package com.never_albert.vampirismadditions.client.model.dracula;

import com.mojang.blaze3d.vertex.PoseStack;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;

public abstract class DraculaModel extends HierarchicalModel<DraculaEntity> implements ArmedModel {
    private static final Vector3f ANIMATION_VECTOR_CACHE = new Vector3f();
    private final ModelPart root;

    protected DraculaModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    protected void animateLooping(AnimationDefinition definition, float ageInTicks, float scale) {
        long timeMs = (long) (ageInTicks * 50.0F);
        KeyframeAnimations.animate(this, definition, timeMs, scale, ANIMATION_VECTOR_CACHE);
    }

    public abstract boolean hasArms();

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
    }
}
