package com.never_albert.vampirismadditions.entity.dracula;

import com.mojang.datafixers.util.Pair;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModSounds;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.IEntityLeader;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import de.teamlapen.vampirism.api.entity.factions.IFactionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DraculaEntity extends PathfinderMob implements IDraculaAnimations, IEntityLeader, IFactionEntity {
    public static final EntityDataAccessor<Integer> FIGHT_STAGE =
        SynchedEntityData.defineId(DraculaEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Long> TRANSFORMATION_START =
        SynchedEntityData.defineId(DraculaEntity.class, EntityDataSerializers.LONG);
    public static final EntityDataAccessor<String> SIPHON_TARGETS =
        SynchedEntityData.defineId(DraculaEntity.class, EntityDataSerializers.STRING);

    public static final int MIST_DURATION = 5 * 20;
    private static final int MIST_COOLDOWN = 30 * 20;
    private static final float HEALTH_SCALE_PER_PLAYER = 0.5F;
    private static final double BOSS_BAR_RANGE_SQ = 64.0 * 64.0;
    private static final byte ANIM_EVENT_BASE = 90;

    private final DraculaAiController aiController = new DraculaAiController(this);
    private final List<Pair<Long, Float>> recentDamage = new ArrayList<>();
    private final Set<ServerPlayer> bossBarPlayers = new HashSet<>();
    private final UUID bossBarId = UUID.randomUUID();

    private long mistStartTime = -1;
    private long mistCooldownUntil = -1;
    private int fightScalePlayers = 1;
    private boolean fightAnnounced = false;
    private float lastSyncedHealthPct = -1.0F;
    private FightStage lastSyncedStage = FightStage.NONE;
    private boolean lastSyncedInvulnerable = false;

    // Client-side animation states
    private final AnimationState attackAnimationState = new AnimationState();
    private final AnimationState transformationAnimationState = new AnimationState();
    private final AnimationState mistAnimationState = new AnimationState();
    private IDraculaAnimations.Animation attackAnimationType = IDraculaAnimations.Animation.NONE;

    public DraculaEntity(EntityType<? extends DraculaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0; // Custom 1000 XP drop over deathTime ticks
    }

    @Override
    public IFaction<?> getFaction() {
        return VReference.VAMPIRE_FACTION;
    }

    @Override
    public LivingEntity getRepresentingEntity() {
        return this;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public void startFight(int playerCount) {
        this.fightScalePlayers = Math.max(1, playerCount);
        this.setState(DraculaState.PASSIVE);
        this.updateAttributes(this.getStage());
        this.setHealth(this.getMaxHealth());
        this.announceSummonIfNeeded();
    }

    public float healthScale() {
        return 1.0F + HEALTH_SCALE_PER_PLAYER * (this.fightScalePlayers - 1);
    }

    public int getFightScalePlayers() {
        return this.fightScalePlayers;
    }

    public void debugSetState(DraculaState state) {
        this.setState(state);
        this.setTransformationStart(-1L);
        this.updateAttributes(this.getStage());
        this.setHealth(this.getMaxHealth());
        this.syncBossBar(true);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.LEFT;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.DRACULA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.DRACULA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.DRACULA_DEATH.get();
    }

    public FightStage getStage() {
        return this.getState().stage;
    }

    @Override
    public void tick() {
        super.tick();
        this.tickTransformation();
        if (this.getState() == DraculaState.MIST) {
            this.tickMistForm();
        }
        if (!this.level().isClientSide() && this.isAlive()) {
            this.updateBossBarPlayers();
            this.syncBossBar(false);
        }
    }

    private void tickMistForm() {
        if (this.level().isClientSide()) {
            return;
        }
        if (this.mistStartTime == -1) {
            this.mistStartTime = this.level().getGameTime();
        }
        if (this.level().getGameTime() - this.mistStartTime > MIST_DURATION) {
            this.setState(DraculaState.RAGED);
            this.mistStartTime = -1;
        }
    }

    @Override
    public boolean isInvulnerable() {
        return super.isInvulnerable()
            || this.isTransforming()
            || this.getState() == DraculaState.MIST
            || this.aiController.hasActiveInvulnerableAction();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        if (super.isInvulnerableTo(damageSource)) return true;
        if (damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        DraculaState state = this.getState();
        if (state.isTransforming || state == DraculaState.MIST || this.aiController.hasActiveInvulnerableAction()) {
            return true;
        }
        if (damageSource.is(DamageTypeTags.IS_PROJECTILE) && (state == DraculaState.PASSIVE || state == DraculaState.DEFAULT)) {
            if (damageSource.getDirectEntity() instanceof Projectile projectile && !this.level().isClientSide()) {
                this.reflectProjectile(projectile);
            }
            return true;
        }
        return false;
    }

    private void reflectProjectile(Projectile projectile) {
        Entity originalOwner = projectile.getOwner();
        Vec3 motion = projectile.getDeltaMovement();
        double speed = Math.max(1.25D, motion.length());
        Vec3 reflected;
        if (originalOwner != null && originalOwner != this && originalOwner.isAlive()) {
            Vec3 toShooter = originalOwner.getEyePosition().subtract(projectile.position());
            reflected = toShooter.lengthSqr() > 1.0E-4 ? toShooter.normalize().scale(speed) : motion.scale(-1.0);
        } else {
            reflected = motion.scale(-1.0);
        }
        projectile.setOwner(this);
        projectile.setDeltaMovement(reflected);
        projectile.hurtMarked = true;
        if (reflected.lengthSqr() > 1.0E-6) {
            projectile.setYRot((float) (Mth.atan2(reflected.x, reflected.z) * (180.0 / Math.PI)));
            projectile.setXRot((float) (Mth.atan2(reflected.y, reflected.horizontalDistance()) * (180.0 / Math.PI)));
            projectile.yRotO = projectile.getYRot();
            projectile.xRotO = projectile.getXRot();
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.2, 0.2, 0.2, 0.1);
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.9F, 1.3F);
    }

    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.deathTime % 5 == 0 && serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                int award = Mth.floor(1000.0F * 0.08F);
                ExperienceOrb.award(serverLevel, this.position(), award);
            }
        }
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    // ==================== BOSS BAR & MESSAGES ====================

    private void announceSummonIfNeeded() {
        if (this.fightAnnounced || !(this.level() instanceof ServerLevel serverLevel)) return;
        this.fightAnnounced = true;
        Component msg = Component.translatable("message.vampirism_additions.dracula.summoned");
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0D))) {
            player.displayClientMessage(msg, false);
        }
    }

    private void broadcastBossMessage(Component message) {
        for (ServerPlayer player : this.bossBarPlayers) {
            player.displayClientMessage(message, false);
        }
    }

    private void updateBossBarPlayers() {
        if (!(this.level() instanceof ServerLevel serverLevel)) return;
        boolean showBar = this.getState() != DraculaState.DEFAULT;
        if (!showBar) return;

        Iterator<ServerPlayer> it = this.bossBarPlayers.iterator();
        while (it.hasNext()) {
            ServerPlayer p = it.next();
            if (!p.isAlive() || p.level() != serverLevel || p.distanceToSqr(this) > BOSS_BAR_RANGE_SQ) {
                ModNetwork.sendDraculaEventRemove(p, this.bossBarId);
                it.remove();
            }
        }

        for (ServerPlayer p : serverLevel.players()) {
            if (p.isAlive() && p.distanceToSqr(this) <= BOSS_BAR_RANGE_SQ && this.bossBarPlayers.add(p)) {
                ModNetwork.sendDraculaEventAdd(p, this.bossBarId, this.getHealth() / this.getMaxHealth(), this.getStage(), this.isInvulnerable());
            }
        }
    }

    private void syncBossBar(boolean force) {
        if (this.bossBarPlayers.isEmpty()) return;
        float pct = Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F);
        FightStage stage = this.getStage();
        boolean invul = this.isInvulnerable();
        if (force || Math.abs(pct - this.lastSyncedHealthPct) > 0.001F || stage != this.lastSyncedStage || invul != this.lastSyncedInvulnerable) {
            this.lastSyncedHealthPct = pct;
            this.lastSyncedStage = stage;
            this.lastSyncedInvulnerable = invul;
            for (ServerPlayer p : this.bossBarPlayers) {
                ModNetwork.sendDraculaEventUpdate(p, this.bossBarId, pct, stage, invul);
            }
        }
    }

    private void clearBossBar() {
        for (ServerPlayer p : this.bossBarPlayers) {
            ModNetwork.sendDraculaEventRemove(p, this.bossBarId);
        }
        this.bossBarPlayers.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.clearBossBar();
        }
        super.remove(reason);
    }

    // ==================== SYNCHED DATA ====================

    public boolean isTransforming() {
        return this.getState().isTransforming;
    }

    public long getTransformationStart() {
        return this.entityData.get(TRANSFORMATION_START);
    }

    private void setTransformationStart(long start) {
        this.entityData.set(TRANSFORMATION_START, start);
    }

    public DraculaState getState() {
        return DraculaState.byOrdinal(this.entityData.get(FIGHT_STAGE));
    }

    private void setState(DraculaState state) {
        this.entityData.set(FIGHT_STAGE, state.ordinal());
    }

    public List<Integer> getSiphonTargets() {
        String raw = this.entityData.get(SIPHON_TARGETS);
        if (raw == null || raw.isEmpty()) return List.of();
        String[] parts = raw.split(",");
        List<Integer> ids = new ArrayList<>(parts.length);
        for (String part : parts) {
            try {
                ids.add(Integer.parseInt(part));
            } catch (NumberFormatException ignored) {
            }
        }
        return ids;
    }

    public void setSiphonTargets(List<Integer> targets) {
        if (targets == null || targets.isEmpty()) {
            this.clearSiphonTargets();
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < targets.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(targets.get(i));
        }
        this.entityData.set(SIPHON_TARGETS, sb.toString());
    }

    public void clearSiphonTargets() {
        if (!this.entityData.get(SIPHON_TARGETS).isEmpty()) {
            this.entityData.set(SIPHON_TARGETS, "");
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FIGHT_STAGE, DraculaState.DEFAULT.ordinal());
        builder.define(TRANSFORMATION_START, -1L);
        builder.define(SIPHON_TARGETS, "");
    }

    // ==================== ATTRIBUTES ====================

    private static double createMaxHealth(FightStage stage) {
        return switch (stage) {
            case PHASE_2 -> 100.0;
            case PHASE_3 -> 200.0;
            default -> 50.0;
        };
    }

    private static double createMovementSpeed(FightStage stage) {
        return stage == FightStage.PHASE_3 ? 0.75 : 0.7;
    }

    private static double createAttackKnockback(FightStage stage) {
        return switch (stage) {
            case PHASE_2 -> 0.5;
            case PHASE_3 -> 2.0;
            default -> 0.0;
        };
    }

    private static double createAttackDamage(FightStage stage) {
        return switch (stage) {
            case NONE, PHASE_1 -> 10.0;
            case PHASE_2 -> 15.0;
            case PHASE_3 -> 20.0;
        };
    }

    private static double createExplosionKnockbackResistance(FightStage stage) {
        return stage == FightStage.PHASE_3 ? 0.2 : 1.0;
    }

    private static double createArmorToughness(FightStage stage) {
        return stage == FightStage.PHASE_3 ? 6.0 : 15.0;
    }

    private void updateAttributes(FightStage stage) {
        setAttr(Attributes.MAX_HEALTH, createMaxHealth(stage) * this.healthScale());
        setAttr(Attributes.ATTACK_DAMAGE, createAttackDamage(stage));
        setAttr(Attributes.ATTACK_KNOCKBACK, createAttackKnockback(stage));
        setAttr(Attributes.KNOCKBACK_RESISTANCE, 1.0);
        setAttr(Attributes.MOVEMENT_SPEED, createMovementSpeed(stage));
        setAttr(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, createExplosionKnockbackResistance(stage));
        setAttr(Attributes.ARMOR, 40.0);
        setAttr(Attributes.ARMOR_TOUGHNESS, createArmorToughness(stage));
    }

    private void setAttr(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
        var inst = this.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(val);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
            .add(Attributes.MAX_HEALTH, createMaxHealth(FightStage.NONE))
            .add(Attributes.ATTACK_DAMAGE, createAttackDamage(FightStage.NONE))
            .add(Attributes.ATTACK_KNOCKBACK, createAttackKnockback(FightStage.NONE))
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.MOVEMENT_SPEED, createMovementSpeed(FightStage.NONE))
            .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.BURNING_TIME, 0.1)
            .add(Attributes.ARMOR, 40.0)
            .add(Attributes.ARMOR_TOUGHNESS, createArmorToughness(FightStage.NONE))
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // ==================== ANIMATIONS ====================

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FIGHT_STAGE.equals(key)) {
            if (this.getState().isTransforming) {
                this.transformationAnimationState.start(this.tickCount);
            } else {
                this.transformationAnimationState.stop();
            }
            if (this.getState() == DraculaState.MIST) {
                this.mistAnimationState.start(this.tickCount);
            } else {
                this.mistAnimationState.stop();
            }
        }
    }

    public AnimationState getAttackAnimationState() {
        return this.attackAnimationState;
    }

    public AnimationState getTransformationAnimationState() {
        return this.transformationAnimationState;
    }

    public AnimationState getMistAnimationState() {
        return this.mistAnimationState;
    }

    public IDraculaAnimations.Animation getAttackAnimationType() {
        return this.attackAnimationType;
    }

    public void triggerAnim(Animation... animations) {
        if (animations.length == 0) return;
        Animation chosen = animations[this.random.nextInt(animations.length)];
        this.attackAnimationType = chosen;
        if (chosen == Animation.NONE) {
            this.attackAnimationState.stop();
        } else {
            this.attackAnimationState.start(this.tickCount);
        }
        if (!this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte) (ANIM_EVENT_BASE + chosen.ordinal()));
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        int animOrdinal = id - ANIM_EVENT_BASE;
        if (animOrdinal >= 0 && animOrdinal < Animation.values().length) {
            Animation anim = Animation.byOrdinal(animOrdinal);
            this.attackAnimationType = anim;
            if (anim == Animation.NONE) {
                this.attackAnimationState.stop();
            } else {
                this.attackAnimationState.start(this.tickCount);
            }
            return;
        }
        super.handleEntityEvent(id);
    }

    // ==================== SERIALIZATION ====================

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("fight_stage")) {
            this.setState(DraculaState.byName(tag.getString("fight_stage")));
        }
        if (tag.contains("transformation_start")) {
            this.setTransformationStart(tag.getLong("transformation_start"));
        }
        this.fightScalePlayers = Math.max(1, tag.getInt("fight_scale_players"));
        this.updateAttributes(this.getStage());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("fight_stage", this.getState().name);
        if (this.getTransformationStart() != -1L) {
            tag.putLong("transformation_start", this.getTransformationStart());
        }
        tag.putInt("fight_scale_players", this.fightScalePlayers);
    }

    // ==================== AI STEP ====================

    @Override
    protected void customServerAiStep() {
        if (!this.isTransforming() && this.level() instanceof ServerLevel serverLevel) {
            this.aiController.tick(serverLevel);
        }
    }

    @Override
    public void aiStep() {
        this.updateSwingTime();
        if (!this.isTransforming()) {
            super.aiStep();
        }
    }

    // ==================== TRANSFORMATION & COMBAT ====================

    protected void tickTransformation() {
        if (!this.isTransforming() || !(this.level() instanceof ServerLevel serverLevel)) return;

        float percentage = (serverLevel.getGameTime() - this.getTransformationStart()) / (float) this.getState().transformTime;
        super.setHealth(Math.max(1.0F, this.getMaxHealth() * Mth.clamp(percentage, 0.0F, 1.0F)));

        if (serverLevel.getGameTime() % 4 == 0) {
            serverLevel.sendParticles(
                new DustColorTransitionOptions(new Vector3f(0.46F, 0.0F, 0.08F), new Vector3f(0.27F, 0.004F, 0.10F), 1.5F),
                this.getX(), this.getY() + this.random.nextDouble() * this.getBbHeight(), this.getZ(),
                4, 0.6, 0.4, 0.6, 0.02
            );
        }

        if (percentage >= 1.0F) {
            this.finishTransformation();
        }
        this.syncBossBar(false);
    }

    private void finishTransformation() {
        DraculaState next = switch (this.getStage()) {
            case PHASE_2 -> DraculaState.RANGED;
            case PHASE_3 -> DraculaState.RAGED;
            default -> DraculaState.PASSIVE;
        };
        this.setState(next);
        this.setTransformationStart(-1L);

        this.level().playSound(null, this.blockPosition(), ModSounds.DRACULA_TRANSFORM_END.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 4, 0.5, 0.5, 0.5, 0.0);
            for (LivingEntity entity : serverLevel.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(10.0))) {
                if (entity != this) {
                    entity.knockback(1.0, this.getX() - entity.getX(), this.getZ() - entity.getZ());
                }
            }
        }
        this.syncBossBar(true);
    }

    private void startTransformation() {
        DraculaState nextStage = switch (this.getStage()) {
            case PHASE_1 -> DraculaState.TRANSFORMING_TO_RANGED;
            case PHASE_2 -> DraculaState.TRANSFORMING_TO_RAGED;
            default -> DraculaState.TRANSFORMING_TO_RAGED;
        };

        if (this.level() instanceof ServerLevel serverLevel) {
            this.aiController.stopAll(serverLevel);
            this.teleportForTransformation(serverLevel);
        }
        this.setTransformationStart(this.level().getGameTime());
        this.setState(nextStage);
        this.updateAttributes(this.getStage());
        this.level().playSound(null, this.blockPosition(), ModSounds.DRACULA_TRANSFORM.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        this.broadcastBossMessage(Component.translatable("message.vampirism_additions.dracula.transformation"));
        this.syncBossBar(true);
    }

    private void teleportForTransformation(ServerLevel serverLevel) {
        Vec3 origin = this.position();
        ServerPlayer nearest = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(32.0D),
            p -> p.isAlive() && !p.isCreative() && !p.isSpectator())
            .stream().min((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this))).orElse(null);

        Vec3 dest = null;
        if (nearest != null) {
            for (int i = 0; i < 6; i++) {
                Vec3 candidate = DefaultRandomPos.getPosAway(this, 16, 6, nearest.position());
                if (candidate != null && candidate.distanceToSqr(origin) >= 36.0D) {
                    dest = candidate;
                    break;
                }
            }
        }
        if (dest == null) {
            for (int i = 0; i < 10; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2.0;
                double dist = 8.0D + this.random.nextDouble() * 8.0D;
                BlockPos.MutableBlockPos pos = BlockPos.containing(origin.x + Math.cos(angle) * dist, origin.y, origin.z + Math.sin(angle) * dist).mutable();
                for (int dy = 0; dy < 6 && serverLevel.noCollision(this, this.getBoundingBox().move(Vec3.atBottomCenterOf(pos.below()).subtract(origin))); dy++) {
                    pos.move(0, -1, 0);
                }
                for (int dy = 0; dy < 6 && !serverLevel.noCollision(this, this.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(origin))); dy++) {
                    pos.move(0, 1, 0);
                }
                Vec3 candidate = Vec3.atBottomCenterOf(pos);
                if (serverLevel.noCollision(this, this.getBoundingBox().move(candidate.subtract(origin)))
                    && !serverLevel.getBlockState(pos.below()).isAir()) {
                    dest = candidate;
                    break;
                }
            }
        }

        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, origin.x, origin.y + 1.0, origin.z, 30, 0.5, 1.0, 0.5, 0.02);
        if (dest != null) {
            serverLevel.playSound(null, this.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
            this.getNavigation().stop();
            this.teleportTo(dest.x, dest.y, dest.z);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, dest.x, dest.y + 1.0, dest.z, 30, 0.5, 1.0, 0.5, 0.02);
            serverLevel.playSound(null, this.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        }
    }

    @Override
    public void setHealth(float health) {
        if (!this.level().isClientSide()
            && this.getState() != DraculaState.RAGED
            && this.getState() != DraculaState.MIST
            && this.damageContainers != null
            && !this.damageContainers.isEmpty()) {
            DamageContainer peek = this.damageContainers.peek();
            if (!peek.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && health <= 0.0F) {
                super.setHealth(1.0F);
                this.startTransformation();
                return;
            }
        }
        super.setHealth(health);
    }

    @Override
    public void heal(float healAmount) {
        super.heal(healAmount);
        if (!this.level().isClientSide()) {
            this.syncBossBar(false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (super.hurt(source, amount)) {
            if (this.level() instanceof ServerLevel serverLevel && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
                this.aiController.recordHurtBy(serverLevel, attacker);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void actuallyHurt(DamageSource damageSource, float amount) {
        DraculaState state = this.getState();
        if (damageSource.is(DamageTypeTags.IS_PROJECTILE)) {
            if (state == DraculaState.RANGED) {
                amount *= 0.5F;
            } else if (state == DraculaState.RAGED && damageSource.getDirectEntity() instanceof AbstractArrow) {
                amount *= 1.5F;
            }
        }
        super.actuallyHurt(damageSource, amount);

        if (damageSource.getEntity() instanceof ServerPlayer player && this.bossBarPlayers.add(player)) {
            ModNetwork.sendDraculaEventAdd(player, this.bossBarId, this.getHealth() / this.getMaxHealth(), this.getStage(), this.isInvulnerable());
        }
        if (this.getState() == DraculaState.DEFAULT) {
            float oldMax = this.getMaxHealth();
            if (this.level() instanceof ServerLevel serverLevel) {
                int playersNearby = serverLevel.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0D),
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator()).size();
                this.fightScalePlayers = Math.max(1, playersNearby);
            }
            this.setState(DraculaState.PASSIVE);
            this.updateAttributes(this.getStage());
            if (this.getMaxHealth() > oldMax && oldMax > 0.0F) {
                super.setHealth(Math.min(this.getMaxHealth(), this.getHealth() * (this.getMaxHealth() / oldMax)));
            }
            this.announceSummonIfNeeded();
        }

        if (this.getState() == DraculaState.PASSIVE && damageSource.getEntity() instanceof LivingEntity attacker) {
            attacker.knockback(0.5D, this.getX() - attacker.getX(), this.getZ() - attacker.getZ());
        }

        if (this.getState() == DraculaState.RAGED) {
            this.recentDamage.add(Pair.of(this.level().getGameTime(), amount));
            this.checkMistFormTrigger();
        }
        this.syncBossBar(false);
    }

    private void checkMistFormTrigger() {
        long gameTime = this.level().getGameTime();
        if (gameTime < this.mistCooldownUntil) return;
        this.recentDamage.removeIf(p -> gameTime - p.getFirst() > 100);
        float total = 0.0F;
        for (Pair<Long, Float> p : this.recentDamage) {
            total += p.getSecond();
        }
        if (total > this.getMaxHealth() * 0.2F) {
            if (this.level() instanceof ServerLevel serverLevel) {
                this.aiController.stopAll(serverLevel);
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 24, 0.6, 1.0, 0.6, 0.02);
                serverLevel.playSound(null, this.blockPosition(), ModSounds.BAT_SWARM.get(), SoundSource.HOSTILE, 1.5F, 0.9F);
            }
            this.setState(DraculaState.MIST);
            this.setTarget(null);
            this.mistStartTime = gameTime;
            this.mistCooldownUntil = gameTime + MIST_COOLDOWN;
            this.recentDamage.clear();
            this.syncBossBar(true);
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (!this.level().isClientSide()) {
            this.broadcastBossMessage(Component.translatable("message.vampirism_additions.dracula.defeated"));
            Set<ServerPlayer> participants = this.collectParticipants(damageSource);
            this.clearBossBar();
            this.grantVictoryRewards(participants);
            int sovereignCount = 15 + this.random.nextInt(34);
            this.spawnAtLocation(new net.minecraft.world.item.ItemStack(com.never_albert.vampirismadditions.registry.ModItems.SOVEREIGN_BLOOD.get(), sovereignCount));
        }
    }

    private Set<ServerPlayer> collectParticipants(DamageSource damageSource) {
        Set<ServerPlayer> candidates = new HashSet<>(this.bossBarPlayers);
        if (damageSource.getEntity() instanceof ServerPlayer sp) {
            candidates.add(sp);
        }
        if (this.getKillCredit() instanceof ServerPlayer sp) {
            candidates.add(sp);
        }
        for (ServerPlayer sp : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
            candidates.add(sp);
        }
        return candidates;
    }

    private void grantVictoryRewards(Set<ServerPlayer> candidates) {
        for (ServerPlayer sp : candidates) {
            sp.giveExperiencePoints(500);
            de.teamlapen.vampirism.entity.factions.FactionPlayerHandler.getOpt(sp).ifPresent(handler -> {
                if (handler.getCurrentFaction() == de.teamlapen.vampirism.api.VReference.HUNTER_FACTION) {
                    if (handler.getCurrentLevel() < 14) {
                        handler.setFactionLevel(de.teamlapen.vampirism.api.VReference.HUNTER_FACTION, 14);
                    }
                    if (handler.getLordLevel() < 5) {
                        handler.setLordLevel(5);
                    }
                    com.never_albert.vampirismadditions.capability.KingData.becomeMarshall(sp);
                    sp.displayClientMessage(Component.translatable("message.vampirism_additions.become_marshall")
                        .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), true);
                    sp.level().playSound(null, sp.blockPosition(), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            });
        }
    }

    // ==================== IEntityLeader ====================

    @Override
    public void decreaseFollowerCount() {
    }

    @Override
    public int getFollowingCount() {
        return 0;
    }

    @Override
    public int getMaxFollowerCount() {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean increaseFollowerCount() {
        return true;
    }
}
