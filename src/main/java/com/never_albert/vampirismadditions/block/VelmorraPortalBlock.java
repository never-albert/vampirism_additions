package com.never_albert.vampirismadditions.block;

import com.never_albert.vampirismadditions.world.VelmorraDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stepping into the Velmorra portal teleports between Overworld and Velmorra.
 */
public class VelmorraPortalBlock extends Block {
    private static final String TAG_COOLDOWN = "vampirism_additions_portal_cd";

    public VelmorraPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        long now = level.getGameTime();
        long until = player.getPersistentData().getLong(TAG_COOLDOWN);
        if (now < until) return;

        player.getPersistentData().putLong(TAG_COOLDOWN, now + 80L);
        if (level.dimension().equals(VelmorraDimension.VELMORRA_LEVEL)) {
            VelmorraDimension.teleportToOverworld(player);
        } else {
            VelmorraDimension.teleportToVelmorra(player);
        }
    }
}
