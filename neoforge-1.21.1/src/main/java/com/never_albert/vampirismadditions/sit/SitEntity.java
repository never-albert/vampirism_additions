package com.never_albert.vampirismadditions.sit;

import com.never_albert.vampirismadditions.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 1:1 backport of Vampirism 2.0 SitEntity (NeoForge 1.21.1).
 */
public class SitEntity extends Entity {
    public static final String KEY_MAX_ROTATION_ANGLE = "MaxRotationAngle";
    public static final String KEY_SHOULD_LOCK_ROTATION = "ShouldLockRotation";

    private float maxRotationAngle = ISittableBlock.DEFAULT_MAX_SIT_ROTATION_ANGLE;
    private boolean shouldLockRotation = true;

    public SitEntity(EntityType<SitEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static @Nullable SitEntity createEntity(Player player, Level level, BlockPos pos, double offset) {
        SitEntity entity = ModEntities.SIT.get().create(level);
        if (entity == null) return null;

        BlockState state = level.getBlockState(pos);
        float rotation = 0.0F;
        if (state.getBlock() instanceof ISittableBlock sittable) {
            rotation = sittable.getSitRotation(state, entity, player);
            entity.maxRotationAngle = sittable.getMaxSitRotationAngle(state, entity, player);
            entity.shouldLockRotation = sittable.shouldLockSittingPlayerRotation(state, entity, player);
        }
        entity.setYRot(rotation);
        entity.setPos(pos.getX() + 0.5D, pos.getY() + offset, pos.getZ() + 0.5D);
        entity.noPhysics = true;
        return entity;
    }

    @Override
    protected void addPassenger(@NotNull Entity passenger) {
        super.addPassenger(passenger);
        float yRot = this.getYRot();
        passenger.setYRot(yRot);
        passenger.yRotO = yRot;
        passenger.setYHeadRot(yRot);
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(yRot);
            living.yBodyRotO = yRot;
            living.yHeadRotO = yRot;
        }
    }

    @Override
    protected void positionRider(@NotNull Entity passenger, @NotNull MoveFunction callback) {
        super.positionRider(passenger, callback);
        if (this.shouldLockRotation) {
            this.clampEntityRotation(passenger);
        }
    }

    protected void clampEntityRotation(Entity entity) {
        entity.setYBodyRot(this.getYRot());
        float yawDifference = Mth.wrapDegrees(entity.getYRot() - this.getYRot());
        float clampedYaw = Mth.clamp(yawDifference, -this.maxRotationAngle, this.maxRotationAngle);
        float correction = clampedYaw - yawDifference;
        entity.yRotO += correction;
        entity.setYRot(entity.getYRot() + correction);
        entity.setYHeadRot(entity.getYRot());
    }

    @Override
    public @NotNull Vec3 getDismountLocationForPassenger(@NotNull LivingEntity passenger) {
        BlockPos pos = blockPosition();
        BlockState state = level().getBlockState(pos);
        Vec3 result = null;

        if (state.getBlock() instanceof ISittableBlock sittable && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            result = sittable.getStandUpLocation(level(), pos, passenger, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }

        discard();
        return result != null ? result : new Vec3(pos.getX() + 0.5D, pos.getY() + 1.01D, pos.getZ() + 0.5D);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof ISittableBlock)) {
                discard();
            }
        }
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        SitUtil.registerSitEntity(level(), blockPosition(), this);
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        this.ejectPassengers();
        SitUtil.unregisterSitEntity(level(), blockPosition());
        super.remove(reason);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        if (tag.contains(KEY_MAX_ROTATION_ANGLE)) {
            this.maxRotationAngle = tag.getFloat(KEY_MAX_ROTATION_ANGLE);
        }
        if (tag.contains(KEY_SHOULD_LOCK_ROTATION)) {
            this.shouldLockRotation = tag.getBoolean(KEY_SHOULD_LOCK_ROTATION);
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putFloat(KEY_MAX_ROTATION_ANGLE, this.maxRotationAngle);
        tag.putBoolean(KEY_SHOULD_LOCK_ROTATION, this.shouldLockRotation);
    }
}
