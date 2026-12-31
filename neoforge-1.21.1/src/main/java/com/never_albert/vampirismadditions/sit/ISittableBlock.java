package com.never_albert.vampirismadditions.sit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 1:1 backport of Vampirism 2.0 ISittableBlock.
 */
public interface ISittableBlock {
    float DEFAULT_MAX_SIT_ROTATION_ANGLE = 120.0F;

    Vec3 getStandUpLocation(Level level, BlockPos pos, Entity entity, Direction facing);

    float getSitRotation(BlockState state, SitEntity sitEntity, Player player);

    default float getMaxSitRotationAngle(BlockState state, SitEntity sitEntity, Player player) {
        return DEFAULT_MAX_SIT_ROTATION_ANGLE;
    }

    default boolean shouldLockSittingPlayerRotation(BlockState state, SitEntity sitEntity, Player player) {
        return true;
    }
}
