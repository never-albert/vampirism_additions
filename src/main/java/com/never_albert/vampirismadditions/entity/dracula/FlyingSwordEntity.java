package com.never_albert.vampirismadditions.entity.dracula;

import com.never_albert.vampirismadditions.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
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

public class FlyingSwordEntity extends Projectile {
    private int lifeTicks = 0;
    private static final int MAX_LIFE = 60;
    private float damage = 5.0F;

    public FlyingSwordEntity(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public FlyingSwordEntity(Level level, LivingEntity owner, LivingEntity target, float damage) {
        this(ModEntities.FLYING_SWORD.get(), level);
        this.setOwner(owner);
        this.damage = damage;
        this.setPos(owner.getX(), owner.getEyeY(), owner.getZ());

        Vec3 direction = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
        this.setDeltaMovement(direction.scale(1.5));
        this.setYRot((float) (Math.atan2(-direction.x, direction.z) * (180.0 / Math.PI)));
        this.setXRot((float) (-Math.asin(direction.y) * (180.0 / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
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

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity entity = result.getEntity();
        if (entity instanceof LivingEntity living && !this.level().isClientSide()) {
            if (living != this.getOwner() && this.level() instanceof ServerLevel serverLevel) {
                Entity owner = this.getOwner();
                DamageSource source = new DamageSource(
                    serverLevel.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(ModEntities.FLYING_SWORD_DAMAGE),
                    this, owner
                );
                living.hurt(source, this.damage);
                this.discard();
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != this.getOwner();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTicks = tag.getInt("LifeTicks");
        if (tag.contains("Damage")) {
            this.damage = tag.getFloat("Damage");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTicks", this.lifeTicks);
        tag.putFloat("Damage", this.damage);
    }
}
