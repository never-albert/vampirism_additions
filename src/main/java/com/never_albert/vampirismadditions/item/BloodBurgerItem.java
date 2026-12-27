package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import de.teamlapen.vampirism.items.VampirismItemBloodFoodItem;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Blood Burger — restores 5 blood to vampires, inflicts Toxicant (Vampirism poison) on humans.
 */
public class BloodBurgerItem extends VampirismItemBloodFoodItem {
    public static final int BLOOD_RESTORED = 5;
    public static final float BLOOD_SATURATION = 0.8F;

    public static final FoodProperties VAMPIRE_FOOD = new FoodProperties.Builder()
        .nutrition(BLOOD_RESTORED)
        .saturationMod(BLOOD_SATURATION)
        .build();

    public static final FoodProperties HUMAN_FOOD = new FoodProperties.Builder()
        .nutrition(5)
        .saturationMod(1.0F)
        .build();

    public BloodBurgerItem(Properties properties) {
        super(VAMPIRE_FOOD, HUMAN_FOOD);
    }

    @NotNull
    @Override
    public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (entity instanceof Player player) {
            VampirePlayer.getOpt(player).ifPresent(v ->
                v.drinkBlood(VAMPIRE_FOOD.getNutrition(), VAMPIRE_FOOD.getSaturationModifier(), new DrinkBloodContext(stack)));
        }
        if (entity instanceof IVampire vampire) {
            vampire.drinkBlood(VAMPIRE_FOOD.getNutrition(), VAMPIRE_FOOD.getSaturationModifier(), new DrinkBloodContext(stack));
            stack.shrink(1);
        } else {
            entity.eat(level, stack);
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        if (!level.isClientSide && !Helper.isVampire(entity)) {
            entity.addEffect(new MobEffectInstance(ModEffects.POISON.get(), 20 * 20, 0));
        }
        return stack;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_burger.blood", BLOOD_RESTORED)
            .withStyle(ChatFormatting.RED));
    }
}
