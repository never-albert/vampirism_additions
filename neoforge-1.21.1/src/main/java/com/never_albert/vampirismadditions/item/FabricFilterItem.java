package com.never_albert.vampirismadditions.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 1:1 backport of Vampirism 26.1.2 Fabric Filter (NeoForge 1.21.1).
 * Durability 4800 (48 blood-grinder operations at 100 wear each).
 * Right-click a Blood Grinder to install: filters meat residues directly into clean Blood at 2x speed.
 */
public class FabricFilterItem extends Item {
    public static final int MAX_DURABILITY = 4800;
    public static final int WEAR_PER_GRIND = 100;

    public FabricFilterItem(Properties properties) {
        super(properties.stacksTo(1).durability(MAX_DURABILITY));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.fabric_filter").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.fabric_filter.use").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
