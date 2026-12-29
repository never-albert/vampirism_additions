package com.never_albert.vampirismadditions.castle;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.config.ModConfig;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Twilight-Forest-style progression barrier enveloping Vampire Castles and their courtyards.
 * Blocks players below the configured Lord Level (default: 5) from walking, flying, teleporting,
 * or breaking/placing blocks inside the castle grounds.
 */
public final class CastleBarrierManager {
    private static final Set<ResourceLocation> CASTLE_STRUCTURES = Set.of(
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire_castle_1"),
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire_castle_2"),
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire_castle_3")
    );

    private static final int BOTTOM_PADDING = 8;
    private static final int TOP_PADDING = 24;
    private static final double SYNC_RANGE = 160.0D;
    private static final int SCAN_CHUNK_RADIUS = 7;

    private static final DustParticleOptions BARRIER_CRIMSON =
        new DustParticleOptions(new Vector3f(0.92F, 0.08F, 0.22F), 1.45F);
    private static final DustParticleOptions BARRIER_VIOLET =
        new DustParticleOptions(new Vector3f(0.62F, 0.06F, 0.55F), 1.15F);

    private static final Map<ResourceKey<Level>, Set<BoundingBox>> RAW_CASTLES = new ConcurrentHashMap<>();
    private static final Map<UUID, List<AABB>> LAST_SYNCED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_MESSAGE_TICK = new HashMap<>();
    private static final Map<UUID, Long> LAST_SOUND_TICK = new HashMap<>();

    private CastleBarrierManager() {}

    public static boolean canBypass(Player player) {
        int minLord = ModConfig.getCastleBarrierMinLordLevel();
        if (minLord <= 0) return true;
        if (player.isCreative() || player.isSpectator()) return true;
        int lordLevel = FactionPlayerHandler.getOpt(player)
            .map(FactionPlayerHandler::getLordLevel)
            .orElse(0);
        return lordLevel >= minLord;
    }

    public static AABB expandCastleBox(BoundingBox bb) {
        int pad = ModConfig.getCastleBarrierCourtyardPadding();
        return new AABB(
            bb.minX() - pad,
            bb.minY() - BOTTOM_PADDING,
            bb.minZ() - pad,
            bb.maxX() + 1 + pad,
            bb.maxY() + 1 + TOP_PADDING,
            bb.maxZ() + 1 + pad
        );
    }

    public static void onChunkLoad(ServerLevel level, ChunkAccess chunk) {
        if (registerCastlesInChunk(level, chunk)) {
            ChunkPos cp = chunk.getPos();
            double cx = cp.getMiddleBlockX();
            double cz = cp.getMiddleBlockZ();
            for (ServerPlayer player : level.players()) {
                double dx = player.getX() - cx;
                double dz = player.getZ() - cz;
                if (dx * dx + dz * dz <= (SYNC_RANGE + 96.0D) * (SYNC_RANGE + 96.0D)) {
                    syncNearbyBarriers(player, true);
                }
            }
        }
    }

    public static void scanAroundPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ChunkPos center = player.chunkPosition();
        for (int dx = -SCAN_CHUNK_RADIUS; dx <= SCAN_CHUNK_RADIUS; dx++) {
            for (int dz = -SCAN_CHUNK_RADIUS; dz <= SCAN_CHUNK_RADIUS; dz++) {
                ChunkAccess chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk != null) {
                    registerCastlesInChunk(level, chunk);
                }
            }
        }
    }

    private static boolean registerCastlesInChunk(ServerLevel level, ChunkAccess chunk) {
        Registry<Structure> structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        boolean added = false;

        Map<Structure, StructureStart> starts = chunk.getAllStarts();
        if (!starts.isEmpty()) {
            for (Map.Entry<Structure, StructureStart> entry : starts.entrySet()) {
                StructureStart start = entry.getValue();
                if (start == null || !start.isValid()) continue;
                ResourceLocation id = structureRegistry.getKey(entry.getKey());
                if (id != null && CASTLE_STRUCTURES.contains(id)) {
                    BoundingBox bb = start.getBoundingBox();
                    if (RAW_CASTLES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(bb)) {
                        added = true;
                    }
                }
            }
        }

        Map<Structure, LongSet> refs = chunk.getAllReferences();
        if (!refs.isEmpty()) {
            for (Map.Entry<Structure, LongSet> entry : refs.entrySet()) {
                ResourceLocation id = structureRegistry.getKey(entry.getKey());
                if (id == null || !CASTLE_STRUCTURES.contains(id)) continue;
                LongIterator it = entry.getValue().iterator();
                while (it.hasNext()) {
                    long packed = it.nextLong();
                    int sx = ChunkPos.getX(packed);
                    int sz = ChunkPos.getZ(packed);
                    ChunkAccess startChunk = level.getChunkSource().getChunkNow(sx, sz);
                    if (startChunk == null) continue;
                    StructureStart start = startChunk.getStartForStructure(entry.getKey());
                    if (start != null && start.isValid()) {
                        BoundingBox bb = start.getBoundingBox();
                        if (RAW_CASTLES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(bb)) {
                            added = true;
                        }
                    }
                }
            }
        }

        return added;
    }

    public static void onLevelUnload(ServerLevel level) {
        RAW_CASTLES.remove(level.dimension());
    }

    public static void onServerStopping() {
        RAW_CASTLES.clear();
        LAST_SYNCED.clear();
        LAST_MESSAGE_TICK.clear();
        LAST_SOUND_TICK.clear();
    }

    public static void onPlayerLoggedOut(Player player) {
        LAST_SYNCED.remove(player.getUUID());
        LAST_MESSAGE_TICK.remove(player.getUUID());
        LAST_SOUND_TICK.remove(player.getUUID());
    }

    public static void onPlayerEnterLevel(ServerPlayer player) {
        scanAroundPlayer(player);
        syncNearbyBarriers(player, true);
    }

    public static List<AABB> getBarriersInDimension(ServerLevel level) {
        Set<BoundingBox> raw = RAW_CASTLES.get(level.dimension());
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        List<AABB> result = new ArrayList<>(raw.size());
        for (BoundingBox bb : raw) {
            result.add(expandCastleBox(bb));
        }
        return result;
    }

    @Nullable
    public static AABB findContainingBarrier(ServerLevel level, double x, double y, double z) {
        if (ModConfig.getCastleBarrierMinLordLevel() <= 0) return null;
        Set<BoundingBox> raw = RAW_CASTLES.get(level.dimension());
        if (raw == null || raw.isEmpty()) return null;
        for (BoundingBox bb : raw) {
            AABB box = expandCastleBox(bb);
            if (box.contains(x, y, z)) {
                return box;
            }
        }
        return null;
    }

    public static boolean isPositionBlocked(ServerLevel level, Player player, double x, double y, double z) {
        if (canBypass(player)) return false;
        return findContainingBarrier(level, x, y, z) != null;
    }

    public static boolean isBlockBlocked(ServerLevel level, Player player, BlockPos pos) {
        return isPositionBlocked(level, player, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    public static void notifyBlocked(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long lastMsg = LAST_MESSAGE_TICK.get(player.getUUID());
        if (lastMsg == null || now - lastMsg >= 40L) {
            LAST_MESSAGE_TICK.put(player.getUUID(), now);
            player.displayClientMessage(
                Component.translatable("message.vampirism_additions.castle_barrier.blocked", ModConfig.getCastleBarrierMinLordLevel())
                    .withStyle(ChatFormatting.RED),
                true
            );
        }
        Long lastSnd = LAST_SOUND_TICK.get(player.getUUID());
        if (lastSnd == null || now - lastSnd >= 12L) {
            LAST_SOUND_TICK.put(player.getUUID(), now);
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7F, 1.45F);
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, 0.65F);
        }
    }

    public static void tickPlayer(ServerPlayer player) {
        if ((player.tickCount % 20) == 0) {
            if ((player.tickCount % 100) == 0) {
                scanAroundPlayer(player);
            }
            syncNearbyBarriers(player, false);
        }

        if (canBypass(player)) return;

        ServerLevel level = player.serverLevel();
        Set<BoundingBox> raw = RAW_CASTLES.get(level.dimension());
        if (raw == null || raw.isEmpty()) return;

        Entity root = player.getRootVehicle();
        AABB checkBox = root.getBoundingBox().inflate(0.18D);

        for (BoundingBox bb : raw) {
            AABB barrier = expandCastleBox(bb);
            if (barrier.intersects(checkBox)) {
                repelFromBarrier(player, root, barrier);
                break;
            }
        }
    }

    private static void repelFromBarrier(ServerPlayer player, Entity root, AABB box) {
        ServerLevel level = player.serverLevel();
        double px = root.getX();
        double py = root.getY();
        double pz = root.getZ();

        double dMinX = Math.max(0.0D, px - box.minX);
        double dMaxX = Math.max(0.0D, box.maxX - px);
        double dMinZ = Math.max(0.0D, pz - box.minZ);
        double dMaxZ = Math.max(0.0D, box.maxZ - pz);
        double dMaxY = Math.max(0.0D, box.maxY - py);
        double dMinY = Math.max(0.0D, (py + root.getBbHeight()) - box.minY);

        double minHoriz = Math.min(Math.min(dMinX, dMaxX), Math.min(dMinZ, dMaxZ));

        double tx = px;
        double ty = py;
        double tz = pz;
        double vx = 0.0D;
        double vy = 0.2D;
        double vz = 0.0D;
        double impactX = px;
        double impactY = py + 1.0D;
        double impactZ = pz;
        int faceAxis = 0; // 0=X, 1=Z, 2=Y

        double pushOut = Math.max(0.85D, root.getBbWidth() * 0.65D + 0.55D);

        if (dMaxY < minHoriz && dMaxY < 4.5D) {
            ty = box.maxY + 0.85D;
            vy = 0.55D;
            impactY = box.maxY;
            faceAxis = 2;
        } else if (dMinY < minHoriz && dMinY < 3.5D) {
            ty = box.minY - root.getBbHeight() - 0.85D;
            vy = -0.45D;
            impactY = box.minY;
            faceAxis = 2;
        } else {
            if (minHoriz == dMinX) {
                tx = box.minX - pushOut;
                vx = -0.75D;
                impactX = box.minX;
                faceAxis = 0;
            } else if (minHoriz == dMaxX) {
                tx = box.maxX + pushOut;
                vx = 0.75D;
                impactX = box.maxX;
                faceAxis = 0;
            } else if (minHoriz == dMinZ) {
                tz = box.minZ - pushOut;
                vz = -0.75D;
                impactZ = box.minZ;
                faceAxis = 1;
            } else {
                tz = box.maxZ + pushOut;
                vz = 0.75D;
                impactZ = box.maxZ;
                faceAxis = 1;
            }

            ty = findSafeEjectionY(level, tx, py, tz, minHoriz > 2.5D);
            impactY = ty + 1.0D;
        }

        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        BatWingsData wings = ModAttachments.getBatWings(player);
        if (wings.isWingsRebornFlying()) {
            wings.setWingsRebornFlight(player, false);
            ModNetwork.syncToTrackingAndSelf(player);
        }

        if (root == player) {
            player.connection.teleport(tx, ty, tz, player.getYRot(), player.getXRot());
            player.setDeltaMovement(vx, vy, vz);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
        } else {
            root.teleportTo(tx, ty, tz);
            root.setDeltaMovement(vx, vy, vz);
            root.hurtMarked = true;
            player.hurtMarked = true;
        }

        spawnImpactParticles(level, impactX, impactY, impactZ, faceAxis);
        notifyBlocked(player);
    }

    private static double findSafeEjectionY(ServerLevel level, double x, double currentY, double z, boolean deepInside) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int by = Mth.floor(currentY);

        if (!deepInside && isClearTwoBlocks(level, bx, by, bz)) {
            return currentY;
        }
        for (int dy = 1; dy <= 8; dy++) {
            if (isClearTwoBlocks(level, bx, by + dy, bz)) {
                return by + dy;
            }
        }
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        return Math.max(surface, level.getMinBuildHeight() + 2);
    }

    private static boolean isClearTwoBlocks(ServerLevel level, int x, int y, int z) {
        BlockPos feet = new BlockPos(x, y, z);
        BlockPos head = feet.above();
        return !level.getBlockState(feet).isSuffocating(level, feet)
            && !level.getBlockState(head).isSuffocating(level, head);
    }

    private static void spawnImpactParticles(ServerLevel level, double x, double y, double z, int faceAxis) {
        double sx = faceAxis == 0 ? 0.08D : 1.15D;
        double sy = faceAxis == 2 ? 0.08D : 1.15D;
        double sz = faceAxis == 1 ? 0.08D : 1.15D;
        level.sendParticles(BARRIER_CRIMSON, x, y, z, 22, sx, sy, sz, 0.02D);
        level.sendParticles(BARRIER_VIOLET, x, y, z, 12, sx, sy, sz, 0.02D);
        level.sendParticles(ParticleTypes.WITCH, x, y, z, 8, sx * 0.7D, sy * 0.7D, sz * 0.7D, 0.05D);
    }

    public static void syncNearbyBarriers(ServerPlayer player, boolean force) {
        ServerLevel level = player.serverLevel();
        List<AABB> nearby = new ArrayList<>();
        if (ModConfig.getCastleBarrierMinLordLevel() > 0) {
            Set<BoundingBox> raw = RAW_CASTLES.get(level.dimension());
            if (raw != null && !raw.isEmpty()) {
                Vec3 pos = player.position();
                for (BoundingBox bb : raw) {
                    AABB box = expandCastleBox(bb);
                    if (distanceToBoxSqr(box, pos.x, pos.y, pos.z) <= SYNC_RANGE * SYNC_RANGE) {
                        nearby.add(box);
                    }
                }
            }
        }
        List<AABB> previous = LAST_SYNCED.get(player.getUUID());
        if (!force && nearby.equals(previous)) {
            return;
        }
        LAST_SYNCED.put(player.getUUID(), nearby);
        ModNetwork.sendCastleBarriers(player, nearby);
    }

    public static double distanceToBoxSqr(AABB box, double x, double y, double z) {
        double dx = Math.max(0.0D, Math.max(box.minX - x, x - box.maxX));
        double dy = Math.max(0.0D, Math.max(box.minY - y, y - box.maxY));
        double dz = Math.max(0.0D, Math.max(box.minZ - z, z - box.maxZ));
        return dx * dx + dy * dy + dz * dz;
    }
}
