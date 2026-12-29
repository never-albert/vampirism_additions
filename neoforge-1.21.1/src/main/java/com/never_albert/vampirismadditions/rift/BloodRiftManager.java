package com.never_albert.vampirismadditions.rift;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.SealedChestBlock;
import com.never_albert.vampirismadditions.blockentity.SealedChestBlockEntity;
import com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModEntities;
import de.teamlapen.vampirism.entity.vampire.VampireBaronEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Manages Blood Rift events during Blood Moons (NeoForge 1.21.1):
 * - Drops a Sealed Chest containing a Crimson Shard guarded by 3 Level-5 Vampire Barons & 5 Ghosts.
 * - Broadcasts coordinates to all online players.
 * - Unlocks chest when all guardians are slain.
 * - Despawns chest & surviving guardians if unclaimed after 20 minutes (24,000 ticks).
 */
@EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public final class BloodRiftManager {
    public static final long EXPIRE_TICKS = 20L * 60L * 20L; // 20 minutes (24,000 ticks)
    private static final int BARON_COUNT = 5;
    private static final int BARON_ENTITY_LEVEL = 4; // 0-indexed -> Level 5 Baron
    private static final int GHOST_COUNT = 5;
    private static final double BLOOD_MOON_RIFT_CHANCE = 0.65D;
    public static final double SEALED_SUPPRESSION_RADIUS = 48.0D;

    private static final String GUARDIAN_TAG = "va_rift_guardian";
    private static final String RIFT_ID_PREFIX = "va_rift_id:";
    private static final String BARON_MINIONS_SPAWNED_TAG = "va_baron_minions_spawned";
    private static final DustParticleOptions CRIMSON_DUST = new DustParticleOptions(new Vector3f(0.95F, 0.06F, 0.22F), 1.6F);

    private BloodRiftManager() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;
        long gameTime = overworld.getGameTime();
        if (gameTime % 20L != 0L) return;

        BloodRiftData data = BloodRiftData.get(overworld);

        // 1. Schedule & trigger a Blood Rift during active Blood Moon nights
        if (BloodMoonManager.isActive(overworld)) {
            long currentDay = Math.floorDiv(overworld.getDayTime(), 24000L);
            if (data.getLastBloodMoonRiftDay() != currentDay) {
                data.setLastBloodMoonRiftDay(currentDay);
                if (overworld.getRandom().nextDouble() < BLOOD_MOON_RIFT_CHANCE) {
                    long delay = 300L + overworld.getRandom().nextInt(1500); // 15s - 90s into Blood Moon
                    data.setScheduledRiftTick(gameTime + delay);
                } else {
                    data.setScheduledRiftTick(-1L);
                }
            }
            if (data.getScheduledRiftTick() > 0L && gameTime >= data.getScheduledRiftTick()) {
                data.setScheduledRiftTick(-1L);
                spawnRiftNearRandomPlayer(overworld);
            }
        } else if (data.getScheduledRiftTick() > 0L) {
            data.setScheduledRiftTick(-1L);
        }

        // 2. Tick active rifts (unlock check & 20-minute expiration)
        Iterator<BloodRiftData.ActiveRift> it = data.getActiveRifts().iterator();
        boolean changed = false;
        while (it.hasNext()) {
            BloodRiftData.ActiveRift rift = it.next();
            if (rift.claimed) {
                it.remove();
                changed = true;
                continue;
            }
            if (gameTime - rift.spawnGameTime >= EXPIRE_TICKS) {
                expireRift(overworld, data, rift);
                it.remove();
                changed = true;
                continue;
            }
            if (!rift.unlocked && overworld.isLoaded(rift.pos)) {
                if (rift.remainingGuardians.isEmpty()) {
                    unlockRift(overworld, rift);
                    changed = true;
                } else if (gameTime % 60L == 0L && hasNearbyPlayer(overworld, rift.pos, 48.0D)) {
                    int before = rift.remainingGuardians.size();
                    pruneDeadOrMissingLoadedGuardians(overworld, rift);
                    if (rift.remainingGuardians.size() != before) {
                        changed = true;
                    }
                    if (rift.remainingGuardians.isEmpty()) {
                        unlockRift(overworld, rift);
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!entity.getTags().contains(GUARDIAN_TAG)) return;

        UUID riftId = extractRiftId(entity);
        if (riftId == null) return;

        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        BloodRiftData data = BloodRiftData.get(overworld);
        BloodRiftData.ActiveRift rift = data.findRift(riftId);
        if (rift == null) return;

        if (rift.remainingGuardians.remove(entity.getUUID())) {
            data.setDirty();
            if (rift.remainingGuardians.isEmpty() && !rift.unlocked) {
                unlockRift(overworld, rift);
                data.setDirty();
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (!entity.getTags().contains(GUARDIAN_TAG)) return;
        UUID riftId = extractRiftId(entity);
        if (riftId == null) return;
        if (event.getLevel() instanceof ServerLevel serverLevel && isExpired(serverLevel, riftId)) {
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onGuardianChangeTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        LivingEntity entity = event.getEntity();
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && entity.getTags().contains(GUARDIAN_TAG) && target.getTags().contains(GUARDIAN_TAG)) {
            event.setCanceled(true);
            if (entity instanceof Mob mob && mob.getTarget() != null && mob.getTarget().getTags().contains(GUARDIAN_TAG)) {
                mob.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onGuardianIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && victim.getTags().contains(GUARDIAN_TAG) && attacker.getTags().contains(GUARDIAN_TAG)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onGuardianDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if (event.getEntity().getTags().contains(GUARDIAN_TAG)) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onGuardianExperienceDrop(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        if (event.getEntity().getTags().contains(GUARDIAN_TAG)) {
            event.setDroppedExperience(0);
            event.setCanceled(true);
        }
    }

    public static boolean isNearSealedRift(ServerLevel level, BlockPos pos, double radius) {
        if (!level.dimension().equals(Level.OVERWORLD)) return false;
        double r2 = radius * radius;
        for (BloodRiftData.ActiveRift rift : BloodRiftData.get(level).getActiveRifts()) {
            if (!rift.unlocked && !rift.claimed && rift.pos.distSqr(pos) <= r2) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static BlockPos spawnRiftNearRandomPlayer(ServerLevel overworld) {
        List<ServerPlayer> players = overworld.players();
        if (players.isEmpty()) return null;
        ServerPlayer anchor = players.get(overworld.getRandom().nextInt(players.size()));
        BlockPos target = findSafeLandingPos(overworld, anchor.blockPosition(), 70, 175);
        if (target == null) return null;
        return spawnRiftAt(overworld, target);
    }

    public static BlockPos spawnRiftAt(ServerLevel overworld, BlockPos landingPos) {
        RandomSource random = overworld.getRandom();
        UUID riftId = UUID.randomUUID();

        // Clear any replaceable block at landing spot and place Sealed Chest
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockState chestState = ModBlocks.SEALED_CHEST.get().defaultBlockState()
            .setValue(SealedChestBlock.FACING, facing)
            .setValue(SealedChestBlock.SEALED, true);
        overworld.setBlock(landingPos, chestState, 3);
        if (overworld.getBlockEntity(landingPos) instanceof SealedChestBlockEntity be) {
            be.initForRift(riftId);
        }

        // Visual meteor impact (visual-only lightning + crimson beam particles + thunder)
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(overworld);
        if (bolt != null) {
            bolt.moveTo(landingPos.getX() + 0.5D, landingPos.getY(), landingPos.getZ() + 0.5D);
            bolt.setVisualOnly(true);
            overworld.addFreshEntity(bolt);
        }
        for (int dy = 0; dy <= 24; dy += 2) {
            overworld.sendParticles(CRIMSON_DUST,
                landingPos.getX() + 0.5D, landingPos.getY() + 0.5D + dy, landingPos.getZ() + 0.5D,
                10, 0.6D, 0.4D, 0.6D, 0.02D);
        }
        overworld.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
            landingPos.getX() + 0.5D, landingPos.getY() + 1.0D, landingPos.getZ() + 0.5D,
            1, 0.0D, 0.0D, 0.0D, 0.0D);
        overworld.playSound(null, landingPos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4F, 0.65F);

        BloodRiftData.ActiveRift rift = new BloodRiftData.ActiveRift(riftId, landingPos, overworld.getGameTime());

        // Spawn 3 Level-5 Vampire Barons
        for (int i = 0; i < BARON_COUNT; i++) {
            double angle = (Math.PI * 2.0D * i) / BARON_COUNT + random.nextDouble() * 0.4D;
            BlockPos spawnPos = findOffsetSurface(overworld, landingPos, angle, 3.0D + random.nextDouble() * 2.0D);
            VampireBaronEntity baron = de.teamlapen.vampirism.core.ModEntities.VAMPIRE_BARON.get().create(overworld);
            if (baron != null) {
                baron.addTag(BARON_MINIONS_SPAWNED_TAG); // Keep guardian count exact (3 barons + 5 ghosts)
                baron.addTag(GUARDIAN_TAG);
                baron.addTag(RIFT_ID_PREFIX + riftId);
                baron.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
                baron.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                baron.setEntityLevel(BARON_ENTITY_LEVEL);
                baron.setHealth(baron.getMaxHealth());
                baron.setPersistenceRequired();
                if (overworld.addFreshEntity(baron)) {
                    rift.remainingGuardians.add(baron.getUUID());
                }
            }
        }

        // Spawn 5 Ghosts
        for (int i = 0; i < GHOST_COUNT; i++) {
            double angle = (Math.PI * 2.0D * i) / GHOST_COUNT + random.nextDouble() * 0.5D;
            BlockPos spawnPos = findOffsetSurface(overworld, landingPos, angle, 4.0D + random.nextDouble() * 3.0D);
            Mob ghost = ModEntities.GHOST.get().create(overworld);
            if (ghost != null) {
                ghost.addTag(GUARDIAN_TAG);
                ghost.addTag(RIFT_ID_PREFIX + riftId);
                ghost.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY() + 0.5D, spawnPos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
                ghost.finalizeSpawn(overworld, overworld.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                ghost.setPersistenceRequired();
                if (overworld.addFreshEntity(ghost)) {
                    rift.remainingGuardians.add(ghost.getUUID());
                }
            }
        }

        BloodRiftData.get(overworld).addRift(rift);

        // Broadcast coordinates to ALL players on the server
        Component broadcast = Component.translatable(
            "message.vampirism_additions.blood_rift.spawned",
            landingPos.getX(), landingPos.getY(), landingPos.getZ()
        ).withStyle(ChatFormatting.DARK_RED);
        for (ServerPlayer p : overworld.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(broadcast);
            p.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.AMBIENT, 0.6F, 0.75F);
        }
        return landingPos;
    }

    public static int refreshAndCountGuardians(ServerLevel level, UUID riftId, BlockPos chestPos) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        BloodRiftData data = BloodRiftData.get(overworld);
        BloodRiftData.ActiveRift rift = data.findRift(riftId);
        if (rift == null || rift.unlocked) return 0;

        int before = rift.remainingGuardians.size();
        pruneDeadOrMissingLoadedGuardians(overworld, rift);
        if (rift.remainingGuardians.size() != before) {
            data.setDirty();
        }
        if (rift.remainingGuardians.isEmpty()) {
            unlockRift(overworld, rift);
            data.setDirty();
        }
        return rift.remainingGuardians.size();
    }

    public static void markShardClaimed(ServerLevel level, UUID riftId) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        BloodRiftData data = BloodRiftData.get(overworld);
        BloodRiftData.ActiveRift rift = data.findRift(riftId);
        if (rift != null && !rift.claimed) {
            rift.claimed = true;
            data.setDirty();
        }
    }

    public static boolean isExpired(ServerLevel level, UUID riftId) {
        return BloodRiftData.get(level).isExpired(riftId);
    }

    public static int clearAllRifts(ServerLevel level) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        BloodRiftData data = BloodRiftData.get(overworld);
        int count = data.getActiveRifts().size();
        for (BloodRiftData.ActiveRift rift : new ArrayList<>(data.getActiveRifts())) {
            expireRift(overworld, data, rift);
        }
        data.getActiveRifts().clear();
        data.setDirty();
        return count;
    }

    private static void unlockRift(ServerLevel overworld, BloodRiftData.ActiveRift rift) {
        rift.unlocked = true;
        if (overworld.isLoaded(rift.pos)) {
            BlockState state = overworld.getBlockState(rift.pos);
            if (state.getBlock() instanceof SealedChestBlock && state.getValue(SealedChestBlock.SEALED)) {
                overworld.setBlock(rift.pos, state.setValue(SealedChestBlock.SEALED, false), 3);
            }
            overworld.sendParticles(CRIMSON_DUST,
                rift.pos.getX() + 0.5D, rift.pos.getY() + 0.8D, rift.pos.getZ() + 0.5D,
                36, 0.7D, 0.7D, 0.7D, 0.05D);
            overworld.playSound(null, rift.pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.1F);
        }
        Component unlockedMsg = Component.translatable("message.vampirism_additions.blood_rift.unlocked")
            .withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : overworld.players()) {
            if (p.blockPosition().distSqr(rift.pos) <= 96.0D * 96.0D) {
                p.sendSystemMessage(unlockedMsg);
            }
        }
    }

    private static void expireRift(ServerLevel overworld, BloodRiftData data, BloodRiftData.ActiveRift rift) {
        data.markExpired(rift.id);

        // Despawn all loaded guardians belonging to this rift
        for (UUID gId : rift.remainingGuardians) {
            Entity entity = overworld.getEntity(gId);
            if (entity != null) {
                overworld.sendParticles(ParticleTypes.SMOKE,
                    entity.getX(), entity.getY() + 1.0D, entity.getZ(),
                    12, 0.4D, 0.6D, 0.4D, 0.02D);
                entity.discard();
            }
        }
        if (overworld.isLoaded(rift.pos)) {
            String tag = RIFT_ID_PREFIX + rift.id;
            for (Entity e : overworld.getEntities((Entity) null, new AABB(rift.pos).inflate(64.0D), ent -> ent.getTags().contains(tag))) {
                e.discard();
            }
            BlockState state = overworld.getBlockState(rift.pos);
            if (state.getBlock() instanceof SealedChestBlock) {
                if (overworld.getBlockEntity(rift.pos) instanceof SealedChestBlockEntity be) {
                    be.clearContent();
                }
                overworld.setBlock(rift.pos, Blocks.AIR.defaultBlockState(), 3);
                overworld.sendParticles(CRIMSON_DUST,
                    rift.pos.getX() + 0.5D, rift.pos.getY() + 0.5D, rift.pos.getZ() + 0.5D,
                    28, 0.6D, 0.6D, 0.6D, 0.04D);
            }
        }

        Component expiredMsg = Component.translatable(
            "message.vampirism_additions.blood_rift.expired",
            rift.pos.getX(), rift.pos.getY(), rift.pos.getZ()
        ).withStyle(ChatFormatting.GRAY);
        for (ServerPlayer p : overworld.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(expiredMsg);
        }
    }

    private static void pruneDeadOrMissingLoadedGuardians(ServerLevel overworld, BloodRiftData.ActiveRift rift) {
        Iterator<UUID> it = rift.remainingGuardians.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity entity = overworld.getEntity(id);
            if (entity == null || !entity.isAlive() || entity.isRemoved()) {
                it.remove();
            }
        }
    }

    private static boolean hasNearbyPlayer(ServerLevel level, BlockPos pos, double radius) {
        double r2 = radius * radius;
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(pos) <= r2) return true;
        }
        return false;
    }

    @Nullable
    private static UUID extractRiftId(Entity entity) {
        for (String tag : entity.getTags()) {
            if (tag.startsWith(RIFT_ID_PREFIX)) {
                try {
                    return UUID.fromString(tag.substring(RIFT_ID_PREFIX.length()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos findSafeLandingPos(ServerLevel level, BlockPos origin, int minDist, int maxDist) {
        RandomSource random = level.getRandom();
        BlockPos fallback = null;
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double dist = minDist + random.nextDouble() * (maxDist - minDist);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 2 || y >= level.getMaxBuildHeight() - 4) continue;
            BlockPos pos = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(pos.below());
            BlockState at = level.getBlockState(pos);
            if (fallback == null) fallback = pos;
            if (below.isSolid() && below.getFluidState().isEmpty() && at.getFluidState().isEmpty() && (at.isAir() || at.canBeReplaced())) {
                return pos;
            }
        }
        return fallback;
    }

    private static BlockPos findOffsetSurface(ServerLevel level, BlockPos center, double angle, double dist) {
        int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
        int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (Math.abs(y - center.getY()) > 12) {
            y = center.getY();
        }
        return new BlockPos(x, y, z);
    }
}
