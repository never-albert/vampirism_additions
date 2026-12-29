package com.never_albert.vampirismadditions.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Crimson Shard obtained from Blood Rift events during a Blood Moon (NeoForge 1.21.1).
 */
public class CrimsonShardItem extends Item {
    public CrimsonShardItem(Properties properties) {
        super(properties.rarity(Rarity.EPIC));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.crimson_shard")
            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
    }
}
