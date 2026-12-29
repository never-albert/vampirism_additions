package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.items.BloodBottleItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 1.7.10 ItemBloodBottleBundle (Forge 1.20.1).
 * Compacts 3 full Blood Bottles into a single stackable item (stacks to 16).
 * Right-click to untie into 3 full Blood Bottles.
 */
public class BloodBottleBundleItem extends Item {
    public static final int BOTTLE_COUNT = 3;

    public BloodBottleBundleItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack result = stack;
        if (!level.isClientSide) {
            boolean consumeSingle = !player.getAbilities().instabuild && stack.getCount() == 1;
            int extraBottles = BOTTLE_COUNT;
            if (consumeSingle) {
                result = BloodBottleItem.getStackWithDamage(BloodBottleItem.AMOUNT);
                extraBottles = BOTTLE_COUNT - 1;
            } else if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            for (int i = 0; i < extraBottles; i++) {
                ItemStack bottle = BloodBottleItem.getStackWithDamage(BloodBottleItem.AMOUNT);
                if (!player.getInventory().add(bottle)) {
                    player.drop(bottle, false);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.9F, 1.0F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.35F, 1.4F);
        }
        return InteractionResultHolder.sidedSuccess(result, level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_bottle_bundle.desc")
            .withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_bottle_bundle.use")
            .withStyle(ChatFormatting.GRAY));
    }
}
