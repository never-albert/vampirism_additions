package com.never_albert.vampirismadditions.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PureLevelItem extends Item {
    public PureLevelItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        int lv = PureLevel.getLevel(stack);
        if (lv >= 0) {
            tooltip.add(new PureLevel(lv).getPurityTooltip());
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
