package com.never_albert.vampirismadditions.sit;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * 1:1 backport of Vampirism 2.0 SitUtil (NeoForge 1.21.1).
 */
public final class SitUtil {
    private static final Map<ResourceLocation, Map<BlockPos, SitEntity>> OCCUPIED = new HashMap<>();

    private SitUtil() {}

    public static boolean registerSitEntity(Level level, BlockPos pos, SitEntity sit) {
        if (level.isClientSide()) return false;

        ResourceLocation dimension = getDimensionId(level);
        Map<BlockPos, SitEntity> map = OCCUPIED.computeIfAbsent(dimension, s -> new HashMap<>());
        SitEntity existing = map.get(pos);

        if (existing != null && existing != sit && existing.isAlive()) {
            sit.discard();
            return false;
        }

        map.put(pos, sit);
        return true;
    }

    public static void unregisterSitEntity(Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        Map<BlockPos, SitEntity> map = OCCUPIED.get(getDimensionId(level));
        if (map != null) {
            map.remove(pos);
        }
    }

    public static @Nullable SitEntity getSitEntity(Level level, BlockPos pos) {
        if (level.isClientSide()) return null;
        Map<BlockPos, SitEntity> map = OCCUPIED.get(getDimensionId(level));
        if (map == null) return null;
        SitEntity sit = map.get(pos);
        if (sit != null && !sit.isAlive()) {
            map.remove(pos);
            return null;
        }
        return sit;
    }

    public static void startSitting(Player player, Level level, BlockPos pos, double offset) {
        if (level.isClientSide()) return;
        if (player.isShiftKeyDown() || isSitting(player)) return;
        if (!isPlayerInRange(player, pos) || isOccupied(level, pos) || !player.getMainHandItem().isEmpty()) return;

        SitEntity sit = SitEntity.createEntity(player, level, pos, offset);
        if (sit != null && registerSitEntity(level, pos, sit)) {
            level.addFreshEntity(sit);
            player.startRiding(sit);
        }
    }

    private static boolean isPlayerInRange(Player player, BlockPos pos) {
        Vec3 playerPos = player.position().add(0.5D, 0.5D, 0.5D);
        Vec3 blockCenter = new Vec3(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);

        double reach = 4.5D;
        AttributeInstance reachAttribute = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (reachAttribute != null) {
            reach = reachAttribute.getValue();
        }

        AABB range = new AABB(
            blockCenter.x - reach, blockCenter.y - reach, blockCenter.z - reach,
            blockCenter.x + reach, blockCenter.y + reach, blockCenter.z + reach
        );
        return range.contains(playerPos);
    }

    public static boolean isOccupied(Level level, BlockPos pos) {
        return getSitEntity(level, pos) != null;
    }

    public static boolean isSitting(Player player) {
        for (Map<BlockPos, SitEntity> map : OCCUPIED.values()) {
            for (SitEntity sit : map.values()) {
                if (sit.isAlive() && sit.hasPassenger(player)) return true;
            }
        }
        return false;
    }

    public static @Nullable Vec3 tryMultipleStandUpLocations(Entity entity, CollisionGetter level, BlockPos... positions) {
        for (BlockPos pos : positions) {
            Vec3 result = DismountHelper.findSafeDismountLocation(entity.getType(), level, pos, true);
            if (result != null) return result;
        }
        return null;
    }

    private static ResourceLocation getDimensionId(Level level) {
        return level.dimension().location();
    }
}
