package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 PureLevelItem (NeoForge 1.21.1).
 */
public class PureLevelItem extends Item {
    public PureLevelItem(Properties properties) {
        super(properties.component(ModDataComponents.PURE_LEVEL.get(), PureLevel.LOW));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PureLevel pl = stack.getOrDefault(ModDataComponents.PURE_LEVEL.get(), PureLevel.LOW);
        if (pl.level() >= 0) {
            tooltip.add(pl.getPurityTooltip());
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
