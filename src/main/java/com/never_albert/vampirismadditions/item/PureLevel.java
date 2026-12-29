package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.items.PureBloodItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * 1:1 backport of Vampirism 26.1.2 PureLevel (Forge 1.20.1, stored in NBT tag "PureLevel").
 */
public record PureLevel(int level) {
    public static final String TAG = "PureLevel";
    public static final PureLevel EMPTY = new PureLevel(-1);
    public static final PureLevel LOW = new PureLevel(0);
    public static final PureLevel SOVEREIGN = new PureLevel(5);
    public static final Style SOVEREIGN_STYLE = Style.EMPTY.withColor(0xFF1785);

    public static ItemStack pureBlood(ItemStack stack, int level) {
        stack.getOrCreateTag().putInt(TAG, Math.max(0, Math.min(5, level)));
        return stack;
    }

    public static ItemStack pureBlood(ItemLike item, int level) {
        return pureBlood(new ItemStack(item), level);
    }

    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        if (stack.hasTag() && stack.getTag().contains(TAG)) {
            return stack.getTag().getInt(TAG);
        }
        if (stack.getItem() instanceof PureLevelItem || stack.getItem() instanceof MaterialVampireSwordItem) {
            return 0;
        }
        if (stack.getItem() instanceof PureBloodItem pbi) {
            return pbi.getLevel();
        }
        if (stack.is(ModItems.SOVEREIGN_BLOOD.get()) || stack.is(ModItems.PURE_BLOOD_5.get())) {
            return 5;
        }
        return -1;
    }

    public MutableComponent getPurityTooltip() {
        int displayNum = Math.max(1, Math.min(6, this.level + 1));
        return formatByPurity(Component.translatable(
            "tooltip.vampirism_additions.blood_purity",
            Component.translatable("tooltip.vampirism_additions.infused.level" + displayNum)
        ));
    }

    public MutableComponent formatByPurity(MutableComponent component) {
        return this.level == 5 ? component.withStyle(SOVEREIGN_STYLE) : component.withStyle(ChatFormatting.DARK_RED);
    }
}
