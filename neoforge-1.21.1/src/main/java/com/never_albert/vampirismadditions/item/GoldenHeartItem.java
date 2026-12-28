package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import de.teamlapen.vampirism.items.VampirismItemBloodFoodItem;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Backport of Vampirism 2.0 Golden Heart & Enchanted Golden Heart.
 * Restores 30 blood and grants Golden Apple / Enchanted Golden Apple buffs to vampires;
 * inflicts Nausea on non-vampires.
 */
public class GoldenHeartItem extends VampirismItemBloodFoodItem {
    public static final int BLOOD_RESTORED = 30;
    public static final float BLOOD_SATURATION = 3.0F;

    public static final FoodProperties VAMPIRE_FOOD = new FoodProperties.Builder()
        .nutrition(BLOOD_RESTORED)
        .saturationModifier(BLOOD_SATURATION)
        .alwaysEdible()
        .build();

    public static final FoodProperties HUMAN_FOOD = new FoodProperties.Builder()
        .nutrition(5)
        .saturationModifier(1.0F)
        .alwaysEdible()
        .build();

    private final boolean enchanted;

    public GoldenHeartItem(Properties properties, boolean enchanted) {
        super(properties.food(HUMAN_FOOD), VAMPIRE_FOOD);
        this.enchanted = enchanted;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return this.enchanted || super.isFoil(stack);
    }

    @NotNull
    @Override
    public ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (entity instanceof Player player) {
            VampirePlayer.getOpt(player).ifPresent(v ->
                v.drinkBlood(VAMPIRE_FOOD.nutrition(), VAMPIRE_FOOD.saturation(), new DrinkBloodContext(stack)));
        }
        if (entity instanceof IVampire vampire) {
            vampire.drinkBlood(VAMPIRE_FOOD.nutrition(), VAMPIRE_FOOD.saturation(), new DrinkBloodContext(stack));
            stack.shrink(1);
        } else {
            entity.eat(level, stack);
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        if (!level.isClientSide) {
            if (Helper.isVampire(entity)) {
                if (this.enchanted) {
                    entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0));
                    entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
                    entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
                } else {
                    entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                    entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
                }
            } else {
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 0));
            }
        }
        return stack;
    }
}
