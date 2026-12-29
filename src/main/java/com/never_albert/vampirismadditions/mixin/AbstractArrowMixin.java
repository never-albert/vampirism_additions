package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.util.IPrecisionArrow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1:1 backport of Vampirism 26.1.2 QuarrelEntity Precision gravity factor (Forge 1.20.1).
 * Scales gravity by gravityFactor ONLY while horizontal speed >= 1.0 (matches MIN_PRECISION_HORIZONTAL_SPEED).
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin extends Entity implements IPrecisionArrow {
    @Unique
    private static final double MIN_PRECISION_HORIZONTAL_SPEED = 1.0D;

    @Unique
    private static final EntityDataAccessor<Float> VA_GRAVITY_FACTOR =
        SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.FLOAT);

    @Shadow
    protected boolean inGround;

    protected AbstractArrowMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void vampirismAdditions$defineGravityFactor(CallbackInfo ci) {
        this.entityData.define(VA_GRAVITY_FACTOR, 1.0F);
    }

    @Override
    public void vampirismAdditions$setGravityFactor(float factor) {
        this.entityData.set(VA_GRAVITY_FACTOR, factor);
    }

    @Override
    public float vampirismAdditions$getGravityFactor() {
        return this.entityData.get(VA_GRAVITY_FACTOR);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void vampirismAdditions$adjustPrecisionGravity(CallbackInfo ci) {
        if (this.inGround || this.isNoGravity()) return;
        float factor = this.vampirismAdditions$getGravityFactor();
        if (factor >= 1.0F) return;
        Vec3 movement = this.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(movement.x * movement.x + movement.z * movement.z);
        if (horizontalSpeed >= MIN_PRECISION_HORIZONTAL_SPEED) {
            // Vanilla AbstractArrow.tick() applies -0.05 to deltaMovement.y when not in ground & not noGravity.
            // Compensate (1 - factor) * 0.05 so effective gravity = 0.05 * factor.
            this.setDeltaMovement(movement.x, movement.y + 0.05D * (1.0D - factor), movement.z);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vampirismAdditions$saveGravityFactor(CompoundTag tag, CallbackInfo ci) {
        float f = this.vampirismAdditions$getGravityFactor();
        if (f != 1.0F) {
            tag.putFloat("GravityFactor", f);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vampirismAdditions$loadGravityFactor(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("GravityFactor")) {
            this.vampirismAdditions$setGravityFactor(tag.getFloat("GravityFactor"));
        }
    }
}
