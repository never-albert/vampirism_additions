package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BloodBurgerItem extends Item {
    public static final int BLOOD_RESTORED = 6;
    public static final float BLOOD_SATURATION = 0.8F;

    public static final FoodProperties FOOD = new FoodProperties.Builder()
        .nutrition(6)
        .saturationMod(0.8F)
        .alwaysEat()
        .build();

    public BloodBurgerItem(Properties properties) {
        super(properties.food(FOOD));
    }

    @NotNull
    @Override
    public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        ItemStack copy = stack.copy();
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof Player player) {
            VampirePlayer.getOpt(player).ifPresent(vampire -> {
                if (vampire.getLevel() > 0) {
                    vampire.drinkBlood(BLOOD_RESTORED, BLOOD_SATURATION, false, new DrinkBloodContext(copy));
                }
            });
        }
        return result;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_burger.blood", BLOOD_RESTORED)
            .withStyle(ChatFormatting.RED));
    }
}
