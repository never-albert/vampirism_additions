package com.never_albert.vampirismadditions.entity;

import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 3-phase Dracula boss ported from Vampirism 2.0.0 with original phase models/textures.
 */
public class DraculaEntity extends Monster {
    private static final EntityDataAccessor<Integer> PHASE =
        SynchedEntityData.defineId(DraculaEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
        Component.translatable("entity.vampirism_additions.dracula").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
        BossEvent.BossBarColor.RED,
        BossEvent.BossBarOverlay.NOTCHED_10
    );

    public DraculaEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 250;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 450.0D)
            .add(Attributes.ATTACK_DAMAGE, 14.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.34D)
            .add(Attributes.FOLLOW_RANGE, 48.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
            .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, 1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public void setPhase(int phase) {
        int clamped = Math.max(1, Math.min(3, phase));
        if (this.getPhase() != clamped) {
            this.entityData.set(PHASE, clamped);
            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    this.getX(), this.getY() + 1.5D, this.getZ(), 50, 0.8D, 1.2D, 0.8D, 0.1D);
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN,
                    SoundSource.HOSTILE, 1.0F, 0.6F + (clamped * 0.15F));
            }
            if (clamped == 2) {
                this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(18.0D);
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.38D);
            } else if (clamped == 3) {
                this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(22.0D);
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.42D);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        float pct = this.getHealth() / this.getMaxHealth();
        this.bossEvent.setProgress(pct);

        if (pct <= 0.33F && this.getPhase() < 3) {
            setPhase(3);
        } else if (pct <= 0.66F && this.getPhase() < 2) {
            setPhase(2);
        }

        // Blood siphon regen pulse in phase 3
        if (this.getPhase() == 3 && this.tickCount % 60 == 0 && this.getTarget() != null) {
            this.heal(3.0F);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                    this.getX(), this.getY() + 1.8D, this.getZ(), 6, 0.5D, 0.5D, 0.5D, 0.05D);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // Exact copy of Vampirism 2.0.0 loot_table/entities/dracula.json: 15..48 sovereign_blood
        int count = 15 + this.random.nextInt(34);
        this.spawnAtLocation(new ItemStack(ModItems.SOVEREIGN_BLOOD.get(), count));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            this.entityData.set(PHASE, Math.max(1, Math.min(3, tag.getInt("Phase"))));
        }
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && source.getEntity() instanceof LivingEntity attacker && this.getPhase() >= 2 && this.random.nextFloat() < 0.15F) {
            // Short bat-blink teleport near attacker
            double tx = attacker.getX() + (this.random.nextDouble() - 0.5D) * 6.0D;
            double tz = attacker.getZ() + (this.random.nextDouble() - 0.5D) * 6.0D;
            this.randomTeleport(tx, attacker.getY(), tz, true);
        }
        return result;
    }
}
