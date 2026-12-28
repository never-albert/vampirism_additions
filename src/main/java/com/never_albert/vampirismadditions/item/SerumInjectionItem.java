package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.core.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Serum Injection (Forge 1.20.1).
 */
public class SerumInjectionItem extends Item {
    public static final float DURATION_SCALE = 0.25F;

    public SerumInjectionItem(Properties properties) {
        super(properties.stacksTo(4));
    }

    @Override
    public @NotNull ItemStack getDefaultInstance() {
        return PotionUtils.setPotion(super.getDefaultInstance(), Potions.HEALING);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
        if (effects.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            for (MobEffectInstance effect : effects) {
                if (effect.getEffect().isInstantenous()) {
                    effect.getEffect().applyInstantenousEffect(player, player, player, effect.getAmplifier(), 1.0D);
                } else {
                    int scaledDur = Math.max(1, Math.round(effect.getDuration() * DURATION_SCALE));
                    player.addEffect(new MobEffectInstance(
                        effect.getEffect(),
                        scaledDur,
                        effect.getAmplifier(),
                        effect.isAmbient(),
                        effect.isVisible(),
                        effect.showIcon()
                    ));
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.7F, 1.5F);
            player.getCooldowns().addCooldown(this, 8);
            if (!player.getAbilities().instabuild) {
                ItemStack emptySyringe = new ItemStack(ModItems.INJECTION_EMPTY.get());
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return InteractionResultHolder.sidedSuccess(emptySyringe, false);
                }
                if (!player.getInventory().add(emptySyringe)) {
                    player.drop(emptySyringe, false);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PotionUtils.addPotionTooltip(stack, tooltip, DURATION_SCALE);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.serum_injection")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
