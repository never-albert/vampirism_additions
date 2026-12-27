package com.never_albert.vampirismadditions.entity.dracula;

import com.never_albert.vampirismadditions.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class FlyingNeedleEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> FLYING =
        SynchedEntityData.defineId(FlyingNeedleEntity.class, EntityDataSerializers.BOOLEAN);

    private int lifeTicks = 0;
    private static final int MAX_LIFE = 100;
    private float damage = 4.0F;
    private int indexOffset = 0;
    private int maxCount = 1;
    private @Nullable UUID draculaUUID;
    private @Nullable DraculaEntity dracula;

    public FlyingNeedleEntity(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public FlyingNeedleEntity(Level level, DraculaEntity owner, float damage, int indexOffset, int maxCount) {
        this(ModEntities.FLYING_NEEDLE.get(), level);
        this.setOwner(owner);
        this.dracula = owner;
        this.draculaUUID = owner.getUUID();
        this.indexOffset = indexOffset;
        this.maxCount = Math.max(1, maxCount);
        this.damage = damage;
        this.setPos(owner.getX(), owner.getEyeY(), owner.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isFlying()) {
            this.tickFlying();
        } else {
            this.tickOrbiting();
        }
    }

    private void tickFlying() {
        this.lifeTicks++;
        if (this.lifeTicks > MAX_LIFE) {
            this.discard();
            return;
        }

        Vec3 movement = this.getDeltaMovement();
        Vec3 nextPos = this.position().add(movement);

        EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult(
            this.level(), this, this.position(), nextPos,
            this.getBoundingBox().expandTowards(movement).inflate(1.0D),
            this::canHitEntity
        );
        if (entityHitResult != null) {
            this.onHit(entityHitResult);
        }

        this.setPos(nextPos);
        if (movement.lengthSqr() > 1.0E-7D) {
            this.setYRot((float) (Math.atan2(-movement.x, movement.z) * (180.0 / Math.PI)));
            this.setXRot((float) (-Math.asin(movement.y / movement.length()) * (180.0 / Math.PI)));
        }
    }

    private void tickOrbiting() {
        if (this.dracula == null && this.draculaUUID != null && this.level() instanceof ServerLevel serverLevel) {
            Entity entity = serverLevel.getEntity(this.draculaUUID);
            if (entity instanceof DraculaEntity d) {
                this.dracula = d;
            }
        }

        if (this.dracula != null && this.dracula.isAlive()) {
            double angle = (this.level().getGameTime() * 0.1) + (this.indexOffset * (Math.PI * 2.0 / this.maxCount));
            double x = this.dracula.getX() + Math.cos(angle) * 1.5;
            double z = this.dracula.getZ() + Math.sin(angle) * 1.5;
            double y = this.dracula.getY() + 1.5 + Math.sin(this.level().getGameTime() * 0.05 + this.indexOffset) * 0.5;

            this.setPos(x, y, z);
            this.setYRot((float) (angle * (180.0 / Math.PI)));
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
        } else if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    public void shoot(LivingEntity target) {
        this.setFlying(true);
        Vec3 direction = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
        this.setDeltaMovement(direction.scale(3.0));
        this.setYRot((float) (Math.atan2(-direction.x, direction.z) * (180.0 / Math.PI)));
        this.setXRot((float) (-Math.asin(direction.y) * (180.0 / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        if (entity instanceof LivingEntity living && !this.level().isClientSide()) {
            if (living != this.getOwner() && this.level() instanceof ServerLevel serverLevel) {
                Entity owner = this.getOwner();
                DamageSource source = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(ModEntities.FLYING_NEEDLE_DAMAGE),
                    this, owner
                );
                living.hurt(source, this.damage);
                this.discard();
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != this.getOwner() && this.isFlying();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FLYING, false);
    }

    public void setFlying(boolean flying) {
        this.entityData.set(FLYING, flying);
    }

    public boolean isFlying() {
        return this.entityData.get(FLYING);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTicks = tag.getInt("life_ticks");
        if (tag.contains("damage")) {
            this.damage = tag.getFloat("damage");
        }
        this.indexOffset = tag.getInt("index_offset");
        this.maxCount = Math.max(1, tag.getInt("max_count"));
        if (tag.hasUUID("dracula_uuid")) {
            this.draculaUUID = tag.getUUID("dracula_uuid");
        }
        this.setFlying(tag.getBoolean("flying"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("life_ticks", this.lifeTicks);
        tag.putFloat("damage", this.damage);
        tag.putInt("index_offset", this.indexOffset);
        tag.putInt("max_count", this.maxCount);
        if (this.draculaUUID != null) {
            tag.putUUID("dracula_uuid", this.draculaUUID);
        }
        tag.putBoolean("flying", this.isFlying());
    }
}
