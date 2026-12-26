package com.never_albert.vampirismadditions.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/**
 * Port of Vampirism 1.7.10 ItemPitchfork (iron sword stats, no crafting recipe, drops from angry villagers).
 */
public class PitchforkItem extends SwordItem {
    public PitchforkItem(Properties properties) {
        super(Tiers.IRON, 3, -2.4F, properties.stacksTo(1));
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }
}
