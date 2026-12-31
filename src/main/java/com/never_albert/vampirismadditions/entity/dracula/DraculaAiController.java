package com.never_albert.vampirismadditions.entity.dracula;

import com.never_albert.vampirismadditions.registry.ModSounds;
import de.teamlapen.vampirism.api.entity.minion.IMinionEntity;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.core.ModEntities;
import de.teamlapen.vampirism.core.ModItems;
import de.teamlapen.vampirism.particle.FlyingBloodEntityParticleOptions;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Full 3-phase AI controller for Dracula, faithfully implementing every behavior and sensor
 * from Vampirism 26.1.2 (SummonProtectors, KeepDistance, NearbyKnockback, SurroundedEscape,
 * SummonVampireBats, FlyingSwordAttack, FlyingNeedleAttack, Backstab, BatSwarmDash,
 * MistForm, AnimatedMeleeAttack, Regeneration, BloodProjectiles, BloodSiphon).
 */
public class DraculaAiController {
    private static final int MAX_SUMMONS = 10;
    private static final int CROSS_ACTION_COOLDOWN = 40;

    private final DraculaEntity dracula;

    // Aggressors, allies, summons, recent attackers
    private final Set<UUID> allies = new HashSet<>();
    private final Set<UUID> aggressors = new HashSet<>();
    private final List<UUID> summons = new ArrayList<>();
    private final Map<UUID, Long> hurtByTimes = new HashMap<>();

    // Cooldowns (gameTime until ready)
    private long actionCooldownUntil = 0;
    private long summonProtectorCooldownUntil = 0;
    private long summonBatsCooldownUntil = 0;
    private long flyingSwordCooldownUntil = 0;
    private long flyingNeedleCooldownUntil = 0;
    private long backstabCooldownUntil = 0;
    private long batSwarmDashCooldownUntil = 0;
    private long regenerationCooldownUntil = 0;
    private long bloodProjectilesCooldownUntil = 0;
    private long bloodSiphonCooldownUntil = 0;
    private long knockbackCooldownUntil = 0;
    private long surroundedCooldownUntil = 0;
    private long meleeCooldownUntil = 0;
    private long idleStrollCooldownUntil = 0;

    // Surrounded sensor state
    private long surroundedSince = -1;

    // Active action state
    public enum ActiveAction {
        NONE,
        FLYING_SWORD,
        FLYING_NEEDLE,
        BACKSTAB,
        REGENERATION,
        BLOOD_PROJECTILES,
        BLOOD_SIPHON
    }

    private ActiveAction activeAction = ActiveAction.NONE;
    private int actionTicks = 0;

    // Flying Sword state
    private boolean swordChanneling = true;
    private int swordAttacksDone = 0;
    private int swordTotalAttacks = 0;
    private final List<LivingEntity> swordTargets = new ArrayList<>();

    // Flying Needle state
    private boolean needleCharging = true;
    private final List<FlyingNeedleEntity> needles = new ArrayList<>();
    private final List<LivingEntity> needleTargets = new ArrayList<>();

    // Backstab state
    private @Nullable Vec3 backstabOrigin;

    // Blood Projectiles state
    private final List<BloodProjectileEntity> spawnedProjectiles = new ArrayList<>();

    public DraculaAiController(DraculaEntity dracula) {
        this.dracula = dracula;
    }

    public boolean hasActiveInvulnerableAction() {
        return this.activeAction == ActiveAction.FLYING_SWORD || this.activeAction == ActiveAction.FLYING_NEEDLE;
    }

    public void recordHurtBy(ServerLevel level, LivingEntity attacker) {
        if (attacker == this.dracula) return;
        long now = level.getGameTime();
        this.aggressors.add(attacker.getUUID());
        this.hurtByTimes.put(attacker.getUUID(), now);
        // Regeneration channel can be interrupted by attacking Dracula
        if (this.activeAction == ActiveAction.REGENERATION) {
            this.activeAction = ActiveAction.NONE;
            this.actionTicks = 0;
            this.regenerationCooldownUntil = now + 30 * 20;
            this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
            level.sendParticles(ParticleTypes.SMOKE, this.dracula.getX(), this.dracula.getY() + 1.4, this.dracula.getZ(), 12, 0.4, 0.5, 0.4, 0.04);
        }
    }

    public void stopAll(ServerLevel level) {
        if (this.activeAction == ActiveAction.FLYING_SWORD) {
            this.dracula.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        if (this.activeAction == ActiveAction.FLYING_NEEDLE) {
            for (FlyingNeedleEntity needle : this.needles) {
                if (needle.isAlive() && !needle.isFlying()) {
                    needle.discard();
                }
            }
            this.needles.clear();
        }
        if (this.activeAction == ActiveAction.BLOOD_SIPHON) {
            this.dracula.clearSiphonTargets();
            this.dracula.triggerAnim(IDraculaAnimations.Animation.NONE);
        }
        this.spawnedProjectiles.clear();
        this.swordTargets.clear();
        this.needleTargets.clear();
        this.activeAction = ActiveAction.NONE;
        this.actionTicks = 0;
        this.surroundedSince = -1;
        this.dracula.getNavigation().stop();
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        cleanupMemory(level, now);

        // Swim in water (Core)
        if (this.dracula.isInWater() && this.dracula.getRandom().nextFloat() < 0.8F) {
            this.dracula.getJumpControl().jump();
        }

        DraculaState state = this.dracula.getState();
        List<LivingEntity> attackables = findAttackables(level);

        if (state == DraculaState.DEFAULT) {
            tickIdle(attackables, now, 0.2F);
            return;
        }

        // If an ongoing multi-tick action is active, tick it first
        if (this.activeAction != ActiveAction.NONE) {
            tickActiveAction(level, attackables, now);
            return;
        }

        switch (state) {
            case PASSIVE -> tickPhase1(level, attackables, now);
            case RANGED -> tickPhase2(level, attackables, now);
            case RAGED -> tickPhase3(level, attackables, now);
            case MIST -> tickMist(attackables);
            default -> {
            }
        }
    }

    private void cleanupMemory(ServerLevel level, long now) {
        this.aggressors.removeIf(uuid -> !(level.getEntity(uuid) instanceof LivingEntity living) || !living.isAlive());
        this.hurtByTimes.entrySet().removeIf(e -> now - e.getValue() > 200);
    }

    private List<LivingEntity> findAttackables(ServerLevel level) {
        List<LivingEntity> nearby = level.getEntitiesOfClass(
            LivingEntity.class,
            this.dracula.getBoundingBox().inflate(32.0D),
            e -> e != this.dracula
                && e.isAlive()
                && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(e)
                && !this.allies.contains(e.getUUID())
                && (e instanceof Player || e instanceof IMinionEntity || Helper.isHunter(e) || this.aggressors.contains(e.getUUID()))
        );
        nearby.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this.dracula)));
        return nearby;
    }

    private void tickIdle(List<LivingEntity> attackables, long now, float speed) {
        if (!attackables.isEmpty() && attackables.get(0).distanceToSqr(this.dracula) < 64.0D) {
            this.dracula.getLookControl().setLookAt(attackables.get(0), 30.0F, 30.0F);
        }
        if (now >= this.idleStrollCooldownUntil && this.dracula.getNavigation().isDone()) {
            Vec3 pos = DefaultRandomPos.getPos(this.dracula, 10, 7);
            if (pos != null) {
                this.dracula.getNavigation().moveTo(pos.x, pos.y, pos.z, speed);
            }
            this.idleStrollCooldownUntil = now + 40 + this.dracula.getRandom().nextInt(40);
        }
    }

    // ==================== PHASE 1 (PASSIVE) ====================

    private void tickPhase1(ServerLevel level, List<LivingEntity> attackables, long now) {
        tickIdle(attackables, now, 0.3F);
        if (now >= this.actionCooldownUntil && now >= this.summonProtectorCooldownUntil) {
            int maxSummons = MAX_SUMMONS + 2 * (this.dracula.getFightScalePlayers() - 1);
            int aliveSummons = countAliveSummons(level);
            if (aliveSummons < maxSummons * 0.7) {
                performSummonProtectors(level);
                this.summonProtectorCooldownUntil = now + 20 * 10;
                this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
            }
        }
    }

    private int countAliveSummons(ServerLevel level) {
        this.summons.removeIf(uuid -> !(level.getEntity(uuid) instanceof LivingEntity living)
            || !living.isAlive()
            || living.distanceToSqr(this.dracula) >= 100.0 * 100.0);
        return this.summons.size();
    }

    private void performSummonProtectors(ServerLevel level) {
        int maxSummons = MAX_SUMMONS + 2 * (this.dracula.getFightScalePlayers() - 1);
        int alive = countAliveSummons(level);
        int spawned = 0;
        int batchLimit = 2 + 2 * this.dracula.getFightScalePlayers();
        while (alive < maxSummons && spawned < batchLimit) {
            LivingEntity summon = summonProtector(level);
            if (summon != null) {
                this.summons.add(summon.getUUID());
                this.allies.add(summon.getUUID());
                alive++;
            }
            spawned++;
        }
    }

    private @Nullable LivingEntity summonProtector(ServerLevel level) {
        RandomSource random = this.dracula.getRandom();
        BlockPos pos = findSummonPos(level, random);
        if (pos == null) return null;
        return SpawnUtil.trySpawnMob(
            ModEntities.VAMPIRE.get(), MobSpawnType.EVENT, level, pos, 5, 3, 3, SpawnUtil.Strategy.ON_TOP_OF_COLLIDER
        ).map(vampire -> {
            vampire.setYRot(random.nextFloat() * 360.0F);
            vampire.setAdvancedLeader(this.dracula);
            vampire.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.AvoidEntityGoal<?>);
            vampire.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, MobEffectInstance.INFINITE_DURATION, 1, false, false));
            Player nearestPlayer = level.getNearestPlayer(vampire, 32.0D);
            if (nearestPlayer != null && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(nearestPlayer)) {
                vampire.setTarget(nearestPlayer);
            }
            return (LivingEntity) vampire;
        }).orElse(null);
    }

    private @Nullable BlockPos findSummonPos(ServerLevel level, RandomSource random) {
        Vec3 from = this.dracula.getEyePosition();
        for (int i = 0; i < 8; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 2.0 + random.nextDouble() * 2.0;
            double x = this.dracula.getX() + Math.cos(angle) * distance;
            double z = this.dracula.getZ() + Math.sin(angle) * distance;
            Vec3 to = new Vec3(x, this.dracula.getY() + 1.0, z);
            HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.dracula));
            if (hit.getType() == HitResult.Type.MISS) {
                return BlockPos.containing(x, this.dracula.getY() + 1.0, z);
            }
        }
        return null;
    }

    // ==================== PHASE 2 (RANGED) ====================

    private void tickPhase2(ServerLevel level, List<LivingEntity> attackables, long now) {
        // Look at nearest
        if (!attackables.isEmpty()) {
            this.dracula.getLookControl().setLookAt(attackables.get(0), 30.0F, 30.0F);
        }

        // Surrounded Escape check (radius 4, threshold 60 ticks, min 2 attackers)
        List<LivingEntity> veryClose = attackables.stream()
            .filter(e -> e.distanceToSqr(this.dracula) < 16.0D)
            .toList();
        if (veryClose.size() >= 2) {
            if (this.surroundedSince == -1) {
                this.surroundedSince = now;
            }
        } else {
            this.surroundedSince = -1;
        }

        if (this.surroundedSince != -1
            && now - this.surroundedSince >= 60
            && now >= this.surroundedCooldownUntil
            && veryClose.size() >= 2) {
            performSurroundedEscape(level, veryClose, now);
            return;
        }

        // Nearby Knockback (radius 4, strength 1.2)
        if (now >= this.knockbackCooldownUntil && !veryClose.isEmpty()) {
            for (LivingEntity e : veryClose) {
                if (this.dracula.hasLineOfSight(e)) {
                    e.knockback(1.2D, this.dracula.getX() - e.getX(), this.dracula.getZ() - e.getZ());
                }
            }
            this.knockbackCooldownUntil = now + 40;
        }

        // Keep Distance (speed 0.6, minDistance 14)
        if (!attackables.isEmpty()) {
            LivingEntity closest = attackables.get(0);
            if (closest.distanceToSqr(this.dracula) < 14.0 * 14.0 && this.dracula.hasLineOfSight(closest)) {
                Vec3 away = this.dracula.position().subtract(closest.position());
                if (away.lengthSqr() > 1.0E-4) {
                    Vec3 dest = this.dracula.position().add(away.normalize().scale(14.0));
                    this.dracula.getNavigation().moveTo(dest.x, dest.y, dest.z, 0.6D);
                }
            }
        }

        // Pick a shuffled Phase 2 action
        if (now >= this.actionCooldownUntil && !attackables.isEmpty()) {
            List<Integer> candidates = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            Collections.shuffle(candidates);
            for (int c : candidates) {
                if (tryStartPhase2Action(c, level, attackables, now)) {
                    return;
                }
            }
        }
    }

    private void performSurroundedEscape(ServerLevel level, List<LivingEntity> entities, long now) {
        double avgX = 0, avgY = 0, avgZ = 0;
        for (LivingEntity e : entities) {
            e.knockback(1.5D, this.dracula.getX() - e.getX(), this.dracula.getZ() - e.getZ());
            e.addEffect(new MobEffectInstance(ModEffects.FREEZE.get(), 40, 1));
            avgX += e.getX();
            avgY += e.getY();
            avgZ += e.getZ();
        }
        Vec3 avgPos = new Vec3(avgX / entities.size(), avgY / entities.size(), avgZ / entities.size());
        Vec3 safePos = DefaultRandomPos.getPosAway(this.dracula, 20, 7, avgPos);
        if (safePos != null) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, this.dracula.getX(), this.dracula.getY() + 1.0, this.dracula.getZ(), 20, 0.5, 1.0, 0.5, 0.02);
            level.playSound(null, this.dracula.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
            this.dracula.teleportTo(safePos.x, safePos.y, safePos.z);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, safePos.x, safePos.y + 1.0, safePos.z, 20, 0.5, 1.0, 0.5, 0.02);
            level.playSound(null, this.dracula.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
        }
        this.surroundedSince = -1;
        this.surroundedCooldownUntil = now + 20 * 10;
        this.flyingSwordCooldownUntil = 0;
        startFlyingSword();
    }

    private boolean tryStartPhase2Action(int idx, ServerLevel level, List<LivingEntity> attackables, long now) {
        return switch (idx) {
            case 0 -> { // Summon Vampire Bats
                if (now >= this.summonBatsCooldownUntil && this.dracula.getHealth() < this.dracula.getMaxHealth() * 0.7F) {
                    summonVampireBats(level);
                    this.summonBatsCooldownUntil = now + 20 * 20;
                    this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
                    yield true;
                }
                yield false;
            }
            case 1 -> { // Flying Sword
                if (now >= this.flyingSwordCooldownUntil) {
                    startFlyingSword();
                    yield true;
                }
                yield false;
            }
            case 2 -> { // Flying Needle
                if (now >= this.flyingNeedleCooldownUntil) {
                    startFlyingNeedle();
                    yield true;
                }
                yield false;
            }
            case 3 -> { // Backstab
                if (now >= this.backstabCooldownUntil) {
                    LivingEntity target = findBackstabTarget(level);
                    if (target != null) {
                        startBackstab(level, target);
                        yield true;
                    }
                }
                yield false;
            }
            case 4 -> { // Bat Swarm Dash
                if (now >= this.batSwarmDashCooldownUntil) {
                    LivingEntity target = attackables.stream()
                        .filter(e -> e.distanceToSqr(this.dracula) < 20.0 * 20.0)
                        .findFirst().orElse(null);
                    if (target != null) {
                        performBatSwarmDash(level, target);
                        this.batSwarmDashCooldownUntil = now + 20 * 20;
                        this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
                        yield true;
                    }
                }
                yield false;
            }
            default -> false;
        };
    }

    // ==================== PHASE 3 (RAGED & MIST) ====================

    private void tickMist(List<LivingEntity> attackables) {
        if (!attackables.isEmpty() && (this.dracula.getNavigation().isDone() || this.dracula.tickCount % 10 == 0)) {
            Vec3 safePos = DefaultRandomPos.getPosAway(this.dracula, 16, 7, attackables.get(0).position());
            if (safePos != null) {
                this.dracula.getNavigation().moveTo(safePos.x, safePos.y, safePos.z, 0.7D);
            }
        }
    }

    private void tickPhase3(ServerLevel level, List<LivingEntity> attackables, long now) {
        // Try Phase 3 actions
        if (now >= this.actionCooldownUntil) {
            List<Integer> candidates = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(candidates);
            for (int c : candidates) {
                if (tryStartPhase3Action(c, level, now)) {
                    return;
                }
            }
        }

        // Chase & Animated Melee Attack (15 tick cooldown) — checked BEFORE NearbyKnockback so hits land reliably!
        LivingEntity target = attackables.isEmpty() ? null : attackables.get(0);
        if (target != null) {
            this.dracula.setTarget(target);
            this.dracula.getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean inMelee = this.dracula.isWithinMeleeAttackRange(target) || this.dracula.distanceToSqr(target) <= 3.0 * 3.0;
            if (inMelee && this.dracula.hasLineOfSight(target)) {
                this.dracula.getNavigation().stop();
                if (now >= this.meleeCooldownUntil) {
                    this.dracula.swing(InteractionHand.MAIN_HAND);
                    this.dracula.triggerAnim(IDraculaAnimations.Animation.ATTACK_1, IDraculaAnimations.Animation.ATTACK_2);
                    this.dracula.doHurtTarget(target);
                    this.meleeCooldownUntil = now + 15;
                }
            } else if (this.dracula.getNavigation().isDone() || now % 4 == 0) {
                this.dracula.getNavigation().moveTo(target, 1.0D);
            }
        } else {
            this.dracula.setTarget(null);
            tickIdle(attackables, now, 0.4F);
        }

        // Nearby Knockback (radius 2, strength 0.5)
        if (now >= this.knockbackCooldownUntil) {
            List<LivingEntity> close = attackables.stream()
                .filter(e -> e.distanceToSqr(this.dracula) < 4.0D && this.dracula.hasLineOfSight(e))
                .toList();
            if (!close.isEmpty()) {
                for (LivingEntity e : close) {
                    e.knockback(0.5D, this.dracula.getX() - e.getX(), this.dracula.getZ() - e.getZ());
                }
                this.knockbackCooldownUntil = now + 40;
            }
        }
    }

    private boolean tryStartPhase3Action(int idx, ServerLevel level, long now) {
        return switch (idx) {
            case 0 -> { // Regeneration
                if (now >= this.regenerationCooldownUntil) {
                    float v = this.dracula.getHealth() / this.dracula.getMaxHealth();
                    float gate = 0.8F;
                    if (v < gate && this.dracula.getRandom().nextFloat() < ((1.0F - v) / gate)) {
                        this.activeAction = ActiveAction.REGENERATION;
                        this.actionTicks = 0;
                        yield true;
                    }
                }
                yield false;
            }
            case 1 -> { // Blood Projectiles
                if (now >= this.bloodProjectilesCooldownUntil) {
                    float hp = this.dracula.getHealth() / this.dracula.getMaxHealth();
                    if (hp >= 0.4F && hp <= 0.8F) {
                        startBloodProjectiles(level);
                        yield true;
                    }
                }
                yield false;
            }
            case 2 -> { // Summon Vampire Bats
                if (now >= this.summonBatsCooldownUntil && this.dracula.getHealth() < this.dracula.getMaxHealth() * 0.7F) {
                    summonVampireBats(level);
                    this.summonBatsCooldownUntil = now + 20 * 20;
                    this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
                    yield true;
                }
                yield false;
            }
            case 3 -> { // Blood Siphon
                if (now >= this.bloodSiphonCooldownUntil && this.dracula.getHealth() < this.dracula.getMaxHealth() * 0.6F) {
                    List<ServerPlayer> victims = findSiphonVictims(level);
                    if (!victims.isEmpty()) {
                        startBloodSiphon(level, victims);
                        yield true;
                    }
                }
                yield false;
            }
            default -> false;
        };
    }

    // ==================== MULTI-TICK ACTIONS ====================

    private void tickActiveAction(ServerLevel level, List<LivingEntity> attackables, long now) {
        this.actionTicks++;
        switch (this.activeAction) {
            case FLYING_SWORD -> tickFlyingSword(level, attackables, now);
            case FLYING_NEEDLE -> tickFlyingNeedle(level, attackables, now);
            case BACKSTAB -> tickBackstab(level, now);
            case REGENERATION -> tickRegeneration(level, now);
            case BLOOD_PROJECTILES -> tickBloodProjectiles(level, attackables, now);
            case BLOOD_SIPHON -> tickBloodSiphon(level, now);
            default -> this.activeAction = ActiveAction.NONE;
        }
    }

    // --- Summon Vampire Bats ---
    private void summonVampireBats(ServerLevel level) {
        int count = 10 + 2 * (this.dracula.getFightScalePlayers() - 1);
        for (int i = 0; i < count; i++) {
            double angle = i * (Math.PI * 2.0 / count);
            double x = this.dracula.getX() + Math.cos(angle) * 2.0;
            double z = this.dracula.getZ() + Math.sin(angle) * 2.0;
            BlockPos pos = BlockPos.containing(x, this.dracula.getY() + 1.5, z);
            SpawnUtil.trySpawnMob(
                ModEntities.BLINDING_BAT.get(), MobSpawnType.EVENT, level, pos, 0, 1, 1, SpawnUtil.Strategy.ON_TOP_OF_COLLIDER
            ).ifPresent(bat -> {
                bat.restrictLiveSpan();
                bat.setTargeting();
            });
        }
    }

    // --- Flying Sword ---
    private void startFlyingSword() {
        this.activeAction = ActiveAction.FLYING_SWORD;
        this.actionTicks = 0;
        this.swordChanneling = true;
        this.swordAttacksDone = 0;
        this.swordTotalAttacks = this.dracula.getRandom().nextInt(7) + 6;
        this.swordTargets.clear();
        this.dracula.getNavigation().stop();
        this.dracula.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HEART_SEEKER_ULTIMATE.get()));
    }

    private void tickFlyingSword(ServerLevel level, List<LivingEntity> attackables, long now) {
        this.dracula.getNavigation().stop();
        if (this.actionTicks > 400) {
            finishFlyingSword(now);
            return;
        }
        if (this.swordChanneling) {
            if (this.actionTicks % 10 == 0) {
                for (LivingEntity target : attackables) {
                    if (target.distanceToSqr(this.dracula) < 15.0 * 15.0 && this.dracula.hasLineOfSight(target)) {
                        level.sendParticles(
                            new FlyingBloodEntityParticleOptions(this.dracula.getId(), true),
                            target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.2, 0.2, 0.2, 0.0
                        );
                        target.hurt(level.damageSources().magic(), 0.5F);
                        if (!this.swordTargets.contains(target)) {
                            this.swordTargets.add(target);
                        }
                    }
                }
            }
            if (this.actionTicks >= 40) {
                if (this.swordTargets.isEmpty() && !attackables.isEmpty()) {
                    this.swordTargets.add(attackables.get(0));
                }
                if (this.swordTargets.isEmpty()) {
                    finishFlyingSword(now);
                } else {
                    this.swordChanneling = false;
                    this.actionTicks = 0;
                }
            }
        } else {
            if (this.actionTicks % 15 == 0) {
                this.swordTargets.removeIf(e -> !e.isAlive());
                if (this.swordAttacksDone >= this.swordTotalAttacks || this.swordTargets.isEmpty()) {
                    finishFlyingSword(now);
                    return;
                }
                LivingEntity target = this.swordTargets.get(this.dracula.getRandom().nextInt(this.swordTargets.size()));
                this.dracula.swing(InteractionHand.MAIN_HAND);
                this.dracula.getLookControl().setLookAt(target, 360.0F, 360.0F);
                float damage = 10.0F + (this.swordTargets.size() * 0.5F);
                level.addFreshEntity(new FlyingSwordEntity(level, this.dracula, target, damage));
                this.dracula.triggerAnim(IDraculaAnimations.Animation.FLYING_SWORD_1, IDraculaAnimations.Animation.FLYING_SWORD_2);
                this.swordAttacksDone++;
            }
        }
    }

    private void finishFlyingSword(long now) {
        this.dracula.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        this.swordTargets.clear();
        this.activeAction = ActiveAction.NONE;
        this.flyingSwordCooldownUntil = now + 30 * 20;
        this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
    }

    // --- Flying Needle ---
    private void startFlyingNeedle() {
        this.activeAction = ActiveAction.FLYING_NEEDLE;
        this.actionTicks = 0;
        this.needleCharging = true;
        this.needles.clear();
        this.needleTargets.clear();
        this.dracula.getNavigation().stop();
    }

    private void tickFlyingNeedle(ServerLevel level, List<LivingEntity> attackables, long now) {
        this.dracula.getNavigation().stop();
        if (this.actionTicks > 400) {
            finishFlyingNeedle(now);
            return;
        }
        if (this.needleCharging) {
            if (this.actionTicks % 10 == 0 && this.needles.size() < 6) {
                FlyingNeedleEntity needle = new FlyingNeedleEntity(level, this.dracula, 50.0F, this.needles.size(), 6);
                level.addFreshEntity(needle);
                this.needles.add(needle);
            }
            if (this.needles.size() == 6 && this.actionTicks >= 80) {
                for (LivingEntity e : attackables) {
                    if (e.distanceToSqr(this.dracula) < 20.0 * 20.0) {
                        this.needleTargets.add(e);
                    }
                }
                if (this.needleTargets.isEmpty()) {
                    finishFlyingNeedle(now);
                } else {
                    this.needleCharging = false;
                    this.actionTicks = 0;
                }
            }
        } else {
            if (this.actionTicks % 10 == 0) {
                this.needles.removeIf(n -> !n.isAlive() || n.isFlying());
                this.needleTargets.removeIf(e -> !e.isAlive());
                if (this.needles.isEmpty() || this.needleTargets.isEmpty()) {
                    finishFlyingNeedle(now);
                    return;
                }
                FlyingNeedleEntity needle = this.needles.remove(0);
                LivingEntity target = this.needleTargets.get(this.dracula.getRandom().nextInt(this.needleTargets.size()));
                this.dracula.getLookControl().setLookAt(target, 360.0F, 360.0F);
                needle.shoot(target);
                this.dracula.triggerAnim(IDraculaAnimations.Animation.NEEDLE_1, IDraculaAnimations.Animation.NEEDLE_2);
                this.actionTicks = 0;
            }
        }
    }

    private void finishFlyingNeedle(long now) {
        for (FlyingNeedleEntity needle : this.needles) {
            if (needle.isAlive() && !needle.isFlying()) {
                needle.discard();
            }
        }
        this.needles.clear();
        this.needleTargets.clear();
        this.activeAction = ActiveAction.NONE;
        this.flyingNeedleCooldownUntil = now + 30 * 20;
        this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
    }

    // --- Backstab ---
    private @Nullable LivingEntity findBackstabTarget(ServerLevel level) {
        for (UUID uuid : this.hurtByTimes.keySet()) {
            if (level.getEntity(uuid) instanceof LivingEntity living && living.isAlive()) {
                double d2 = living.distanceToSqr(this.dracula);
                if (d2 > 25.0D && d2 < 400.0D) {
                    return living;
                }
            }
        }
        return null;
    }

    private void startBackstab(ServerLevel level, LivingEntity target) {
        this.activeAction = ActiveAction.BACKSTAB;
        this.actionTicks = 0;
        this.backstabOrigin = this.dracula.position();
        Vec3 lookFlat = new Vec3(target.getLookAngle().x, 0.0, target.getLookAngle().z);
        Vec3 preferred = lookFlat.lengthSqr() > 1.0E-4
            ? target.position().add(lookFlat.normalize().scale(-1.5))
            : target.position().add(target.getLookAngle().scale(-1.5));
        Vec3 safeDest = findDashDestination(level, preferred, target.position());

        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.dracula.getX(), this.dracula.getY() + 1.0, this.dracula.getZ(), 12, 0.3, 0.8, 0.3, 0.02);
        level.playSound(null, this.dracula.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 1.2F, 1.1F);
        this.dracula.teleportTo(safeDest.x, safeDest.y, safeDest.z);
        this.dracula.lookAt(target, 360.0F, 360.0F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, safeDest.x, safeDest.y + 1.0, safeDest.z, 12, 0.3, 0.8, 0.3, 0.02);
        this.dracula.doHurtTarget(target);
        this.dracula.swing(InteractionHand.MAIN_HAND);
    }

    private void tickBackstab(ServerLevel level, long now) {
        if (this.actionTicks >= 20) {
            if (this.backstabOrigin != null) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, this.dracula.getX(), this.dracula.getY() + 1.0, this.dracula.getZ(), 12, 0.3, 0.8, 0.3, 0.02);
                level.playSound(null, this.dracula.blockPosition(), ModSounds.DRACULA_TELEPORT.get(), SoundSource.HOSTILE, 1.2F, 1.1F);
                this.dracula.teleportTo(this.backstabOrigin.x, this.backstabOrigin.y, this.backstabOrigin.z);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, this.backstabOrigin.x, this.backstabOrigin.y + 1.0, this.backstabOrigin.z, 12, 0.3, 0.8, 0.3, 0.02);
            }
            this.backstabOrigin = null;
            this.activeAction = ActiveAction.NONE;
            this.backstabCooldownUntil = now + 15 * 20;
            this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
        }
    }

    // --- Bat Swarm Dash ---
    private void performBatSwarmDash(ServerLevel level, LivingEntity target) {
        Vec3 start = this.dracula.position();
        Vec3 direction = target.position().subtract(start);
        if (direction.lengthSqr() < 0.01) return;
        Vec3 flatDirection = new Vec3(direction.x, 0, direction.z).normalize();
        Vec3 destination = findDashDestination(level, target.position().add(flatDirection.scale(6.0)), target.position());

        level.playSound(null, this.dracula.blockPosition(), ModSounds.BAT_SWARM.get(), SoundSource.HOSTILE, 2.0F, 1.0F);

        Vec3 path = destination.subtract(start);
        double pathLength = path.length();
        Vec3 pathDirection = pathLength > 1.0E-4 ? path.normalize() : flatDirection;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.dracula.getBoundingBox().expandTowards(path).inflate(1.5))) {
            if (victim == this.dracula) continue;
            Vec3 center = victim.position().add(0, victim.getBbHeight() / 2.0, 0);
            Vec3 toVictim = center.subtract(start);
            double along = Mth.clamp(toVictim.dot(pathDirection), 0.0, pathLength);
            if (start.add(pathDirection.scale(along)).distanceToSqr(center) <= 1.5 * 1.5) {
                victim.hurt(level.damageSources().mobAttack(this.dracula), 8.0F);
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
            }
        }

        int steps = Math.max(1, (int) Math.ceil(pathLength * 2.0));
        for (int i = 0; i <= steps; i++) {
            Vec3 pos = start.add(pathDirection.scale(pathLength * i / steps));
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + 1.0, pos.z, 2, 0.3, 0.4, 0.3, 0.01);
        }

        this.dracula.getNavigation().stop();
        this.dracula.teleportTo(destination.x, destination.y, destination.z);
        this.dracula.lookAt(target, 360.0F, 360.0F);
    }

    private Vec3 findDashDestination(ServerLevel level, Vec3 preferred, Vec3 fallback) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(preferred).mutable();
        for (int i = 0; i < 8 && level.noCollision(this.dracula, this.dracula.getBoundingBox().move(Vec3.atBottomCenterOf(pos.below()).subtract(this.dracula.position()))); i++) {
            pos.move(0, -1, 0);
        }
        for (int i = 0; i < 8 && !level.noCollision(this.dracula, this.dracula.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(this.dracula.position()))); i++) {
            pos.move(0, 1, 0);
        }
        Vec3 destination = Vec3.atBottomCenterOf(pos);
        if (level.noCollision(this.dracula, this.dracula.getBoundingBox().move(destination.subtract(this.dracula.position())))) {
            return destination;
        }
        return fallback;
    }

    // --- Regeneration (interruptible by damage) ---
    private void tickRegeneration(ServerLevel level, long now) {
        this.dracula.getNavigation().stop();
        this.dracula.heal(this.dracula.getMaxHealth() * 0.2F / 200.0F);
        if (this.actionTicks % 10 == 0) {
            level.sendParticles(ParticleTypes.HEART, this.dracula.getX(), this.dracula.getY() + 2.2, this.dracula.getZ(), 2, 0.5, 0.3, 0.5, 0.02);
        }
        if (this.actionTicks >= 200) {
            this.activeAction = ActiveAction.NONE;
            this.regenerationCooldownUntil = now + 60 * 20;
            this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
        }
    }

    // --- Blood Projectiles ---
    private void startBloodProjectiles(ServerLevel level) {
        this.activeAction = ActiveAction.BLOOD_PROJECTILES;
        this.actionTicks = 0;
        this.spawnedProjectiles.clear();
        this.dracula.hurt(level.damageSources().magic(), this.dracula.getMaxHealth() * 0.05F);
        this.dracula.getNavigation().stop();
    }

    private void tickBloodProjectiles(ServerLevel level, List<LivingEntity> attackables, long now) {
        this.dracula.getNavigation().stop();
        if (this.actionTicks <= 100 && this.actionTicks % 10 == 0) {
            double angle = (this.actionTicks / 10.0) * (Math.PI * 2.0 / 10.0);
            double x = this.dracula.getX() + Math.cos(angle) * 2.0;
            double z = this.dracula.getZ() + Math.sin(angle) * 2.0;
            double y = this.dracula.getY() + 1.5;

            BloodProjectileEntity projectile = new BloodProjectileEntity(level, this.dracula, Vec3.ZERO);
            projectile.setPos(x, y, z);
            projectile.setNoGravity(true);
            projectile.setMaxTicks(200);
            level.addFreshEntity(projectile);
            this.spawnedProjectiles.add(projectile);
        }
        if (this.actionTicks == 100) {
            double yAdjust = 0.0;
            if (!attackables.isEmpty()) {
                LivingEntity nearest = attackables.get(0);
                double dist = Math.max(4.0, Math.sqrt(nearest.distanceToSqr(this.dracula)));
                yAdjust = Mth.clamp((nearest.getY() + nearest.getBbHeight() * 0.5 - (this.dracula.getY() + 1.5)) / dist, -0.35, 0.35);
            }
            for (BloodProjectileEntity projectile : this.spawnedProjectiles) {
                if (projectile.isAlive()) {
                    Vec3 radial = projectile.position().subtract(this.dracula.position().add(0, 1.5, 0)).normalize();
                    Vec3 direction = new Vec3(radial.x, radial.y + yAdjust, radial.z).normalize();
                    projectile.setDeltaMovement(direction.scale(0.55));
                    projectile.setMotionFactor(1.0F);
                }
            }
        }
        if (this.actionTicks >= 120) {
            this.spawnedProjectiles.clear();
            this.activeAction = ActiveAction.NONE;
            this.bloodProjectilesCooldownUntil = now + 30 * 20;
            this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
        }
    }

    // --- Blood Siphon ---
    private List<ServerPlayer> findSiphonVictims(ServerLevel level) {
        return level.getEntitiesOfClass(
            ServerPlayer.class,
            this.dracula.getBoundingBox().inflate(12.0D),
            player -> player.isAlive() && !player.isSpectator() && !player.isCreative()
        );
    }

    private void startBloodSiphon(ServerLevel level, List<ServerPlayer> victims) {
        this.activeAction = ActiveAction.BLOOD_SIPHON;
        this.actionTicks = 0;
        this.dracula.getNavigation().stop();
        this.dracula.setSiphonTargets(victims.stream().map(Entity::getId).toList());
        this.dracula.triggerAnim(IDraculaAnimations.Animation.BLOOD_SIPHON);
        level.playSound(null, this.dracula.blockPosition(), ModSounds.DRACULA_SIPHON.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    private void tickBloodSiphon(ServerLevel level, long now) {
        this.dracula.getNavigation().stop();
        List<ServerPlayer> victims = findSiphonVictims(level);
        this.dracula.setSiphonTargets(victims.stream().map(Entity::getId).toList());
        if (victims.isEmpty() || this.actionTicks >= 80) {
            this.dracula.clearSiphonTargets();
            this.dracula.triggerAnim(IDraculaAnimations.Animation.NONE);
            this.activeAction = ActiveAction.NONE;
            this.bloodSiphonCooldownUntil = now + 30 * 20;
            this.actionCooldownUntil = now + CROSS_ACTION_COOLDOWN;
            return;
        }
        if (now % 10 == 0) {
            float drained = 0.0F;
            for (ServerPlayer victim : victims) {
                if (victim.hurt(level.damageSources().indirectMagic(this.dracula, this.dracula), 1.5F)) {
                    drained += 1.5F;
                }
            }
            if (drained > 0.0F) {
                this.dracula.heal(drained * 1.5F);
            }
        }
    }
}
