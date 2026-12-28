package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.core.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Serum Injection (NeoForge 1.21.1).
 * Stacks up to 4; right-clicking instantly injects the stored potion at 25% duration
 * with an 8-tick cooldown and returns an empty syringe.
 */
public class SerumInjectionItem extends Item {
    public static final float DURATION_SCALE = 0.25F;

    public SerumInjectionItem(Properties properties) {
        super(properties
            .stacksTo(4)
            .component(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
    }

    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.HEALING));
        return stack;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (!contents.hasEffects()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            for (MobEffectInstance effect : contents.getAllEffects()) {
                if (effect.getEffect().value().isInstantenous()) {
                    effect.getEffect().value().applyInstantenousEffect(player, player, player, effect.getAmplifier(), 1.0D);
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
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        contents.addPotionTooltip(tooltip::add, DURATION_SCALE, context.tickRate());
        tooltip.add(Component.translatable("tooltip.vampirism_additions.serum_injection")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
