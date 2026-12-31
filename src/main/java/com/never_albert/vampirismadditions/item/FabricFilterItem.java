package com.never_albert.vampirismadditions.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 1:1 backport of Vampirism 26.1.2 Fabric Filter (Forge 1.20.1).
 */
public class FabricFilterItem extends Item {
    public static final int MAX_DURABILITY = 4800;
    public static final int WEAR_PER_GRIND = 100;

    public FabricFilterItem(Properties properties) {
        super(properties.stacksTo(1).durability(MAX_DURABILITY));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.fabric_filter").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.fabric_filter.use").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
