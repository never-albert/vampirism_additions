package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.items.VampirismItemBloodFoodItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Blood Burger — behaves exactly like Vampirism's Human Heart.
 */
public class BloodBurgerItem extends VampirismItemBloodFoodItem {
    public static final int BLOOD_RESTORED = 20;

    public static final FoodProperties VAMPIRE_FOOD = new FoodProperties.Builder()
        .nutrition(BLOOD_RESTORED)
        .saturationMod(1.5F)
        .build();

    public static final FoodProperties HUMAN_FOOD = new FoodProperties.Builder()
        .nutrition(5)
        .saturationMod(1.0F)
        .build();

    public BloodBurgerItem(Properties properties) {
        super(VAMPIRE_FOOD, HUMAN_FOOD);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_burger.blood", BLOOD_RESTORED)
            .withStyle(ChatFormatting.RED));
    }
}
