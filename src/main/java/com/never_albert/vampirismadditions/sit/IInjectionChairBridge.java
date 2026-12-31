package com.never_albert.vampirismadditions.sit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Bridge interface implemented by MedChairBlockMixin to allow using injections while seated.
 */
public interface IInjectionChairBridge {
    boolean vampirismAdditions$tryUseInjection(Player target, Player actor, Level level, ItemStack stack, BlockPos pos, InteractionHand hand);
}
