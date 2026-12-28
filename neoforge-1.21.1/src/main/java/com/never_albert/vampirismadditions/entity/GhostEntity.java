package com.never_albert.vampirismadditions.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class GhostEntity extends Monster {
    private boolean charging = false;
    private int attackCooldown = 0;

    public GhostEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new GhostMoveControl(this);
        this.xpReward = 8;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 26.0D)
            .add(Attributes.ATTACK_DAMAGE, 6.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.35D)
            .add(Attributes.FLYING_SPEED, 0.45D)
            .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    public static boolean checkGhostSpawnRules(EntityType<GhostEntity> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Monster.checkMonsterSpawnRules(type, level, spawnType, pos, random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new GhostChargeAttackGoal(this));
        this.goalSelector.addGoal(6, new GhostRandomMoveGoal(this));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
    }

    public boolean isCharging() {
        return this.charging;
    }

    public void setCharging(boolean charging) {
        this.charging = charging;
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        super.move(type, pos);
    }

    @Override
    public void tick() {
        LivingEntity target = this.getTarget();
        boolean canPhase = target != null
            && target.isAlive()
            && this.distanceToSqr(target) < 144.0D
            && this.getY() > this.level().getMinBuildHeight() + 4;
        this.noPhysics = canPhase;

        super.tick();

        this.noPhysics = false;
        this.setNoGravity(true);

        if (this.attackCooldown > 0) {
            this.attackCooldown--;
        }

        if (this.level().isClientSide()) {
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(
                    ParticleTypes.SOUL,
                    this.getRandomX(0.5D),
                    this.getY() + 0.3D + this.random.nextDouble() * 1.1D,
                    this.getRandomZ(0.5D),
                    0.0D, 0.02D, 0.0D
                );
            }
        } else if (this.isAlive() && this.isSunBurnTick()) {
            this.igniteForSeconds(4.0F);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            if (this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SOUL, living.getX(), living.getY() + 1.0D, living.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.03D);
            }
        }
        return hit;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + this.random.nextFloat() * 0.25F;
    }

    private static class GhostMoveControl extends MoveControl {
        private final GhostEntity ghost;

        public GhostMoveControl(GhostEntity ghost) {
            super(ghost);
            this.ghost = ghost;
        }

        @Override
        public void tick() {
            if (this.operation == Operation.MOVE_TO) {
                Vec3 diff = new Vec3(this.wantedX - this.ghost.getX(), this.wantedY - this.ghost.getY(), this.wantedZ - this.ghost.getZ());
                double dist = diff.length();
                if (dist < this.ghost.getBoundingBox().getSize()) {
                    this.operation = Operation.WAIT;
                    this.ghost.setDeltaMovement(this.ghost.getDeltaMovement().scale(0.5D));
                } else {
                    this.ghost.setDeltaMovement(this.ghost.getDeltaMovement().add(diff.scale(this.speedModifier * 0.05D / dist)));
                    if (this.ghost.getTarget() == null) {
                        Vec3 vel = this.ghost.getDeltaMovement();
                        this.ghost.setYRot(-((float) Mth.atan2(vel.x, vel.z)) * (180.0F / (float) Math.PI));
                        this.ghost.yBodyRot = this.ghost.getYRot();
                    } else {
                        double dx = this.ghost.getTarget().getX() - this.ghost.getX();
                        double dz = this.ghost.getTarget().getZ() - this.ghost.getZ();
                        this.ghost.setYRot(-((float) Mth.atan2(dx, dz)) * (180.0F / (float) Math.PI));
                        this.ghost.yBodyRot = this.ghost.getYRot();
                    }
                }
            }
        }
    }

    private static class GhostChargeAttackGoal extends Goal {
        private final GhostEntity ghost;

        public GhostChargeAttackGoal(GhostEntity ghost) {
            this.ghost = ghost;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.ghost.getTarget();
            return target != null && target.isAlive() && !this.ghost.getMoveControl().hasWanted();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = this.ghost.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() {
            LivingEntity target = this.ghost.getTarget();
            if (target != null) {
                Vec3 eye = target.getEyePosition();
                this.ghost.getMoveControl().setWantedPosition(eye.x, eye.y - 0.3D, eye.z, 1.15D);
                this.ghost.setCharging(true);
            }
        }

        @Override
        public void stop() {
            this.ghost.setCharging(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = this.ghost.getTarget();
            if (target == null) return;
            if (this.ghost.getBoundingBox().inflate(0.35D).intersects(target.getBoundingBox())) {
                if (this.ghost.attackCooldown <= 0) {
                    this.ghost.doHurtTarget(target);
                    this.ghost.attackCooldown = 22;
                }
                this.ghost.setCharging(false);
            } else {
                double distSq = this.ghost.distanceToSqr(target);
                if (distSq < 196.0D) {
                    Vec3 eye = target.getEyePosition();
                    this.ghost.getMoveControl().setWantedPosition(eye.x, eye.y - 0.3D, eye.z, 1.15D);
                    this.ghost.setCharging(true);
                }
            }
        }
    }

    private static class GhostRandomMoveGoal extends Goal {
        private final GhostEntity ghost;

        public GhostRandomMoveGoal(GhostEntity ghost) {
            this.ghost = ghost;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !this.ghost.getMoveControl().hasWanted() && this.ghost.getRandom().nextInt(reducedTickDelay(7)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void tick() {
            BlockPos origin = this.ghost.blockPosition();
            for (int i = 0; i < 3; i++) {
                BlockPos target = origin.offset(
                    this.ghost.getRandom().nextInt(15) - 7,
                    this.ghost.getRandom().nextInt(7) - 3,
                    this.ghost.getRandom().nextInt(15) - 7
                );
                if (this.ghost.level().isEmptyBlock(target)) {
                    this.ghost.getMoveControl().setWantedPosition(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, 0.45D);
                    if (this.ghost.getTarget() == null) {
                        this.ghost.getLookControl().setLookAt(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, 180.0F, 20.0F);
                    }
                    break;
                }
            }
        }
    }
}
