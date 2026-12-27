package com.never_albert.vampirismadditions.entity.dracula;

import com.never_albert.vampirismadditions.registry.ModEntities;
import com.never_albert.vampirismadditions.registry.ModSounds;
import de.teamlapen.vampirism.entity.DarkBloodProjectileEntity;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class BloodProjectileEntity extends DarkBloodProjectileEntity {
    public BloodProjectileEntity(EntityType<? extends BloodProjectileEntity> type, Level world) {
        super(type, world);
    }

    public BloodProjectileEntity(Level world, LivingEntity shooter, Vec3 accel) {
        super(ModEntities.BLOOD_PROJECTILE.get(), world);
        this.setOwner(shooter);
        this.setPos(shooter.getX(), shooter.getEyeY(), shooter.getZ());
        this.setDeltaMovement(accel);
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.blockPosition(), ModSounds.BLOOD_PROJECTILE_HIT.get(), SoundSource.HOSTILE, 0.8F, 1.0F);
            if (result.getType() == HitResult.Type.ENTITY) {
                Entity entity = ((EntityHitResult) result).getEntity();
                if (entity instanceof LivingEntity && entity != this.getOwner()) {
                    if (this.getOwner() instanceof DraculaEntity dracula) {
                        dracula.heal(dracula.getMaxHealth() * 0.005F);
                    }
                }
            }
        }
        super.onHit(result);
    }
}
