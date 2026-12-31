package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.config.VampirismConfig;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 1.7.10 ItemWeakVampireFang.
 * Turns non-vampire players into vampires via Sanguinare after 35 minutes.
 */
public class WeakVampireFangItem extends Item {
    public static final int SANGUINARE_DURATION_TICKS = 35 * 60 * 20;

    public WeakVampireFangItem(Properties properties) {
        super(properties);
    }

    @NotNull
    @Override
    public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (VampirismConfig.SERVER.disableFangInfection.get()) {
                player.displayClientMessage(Component.translatable("text.vampirism.deactivated_by_serveradmin"), true);
            } else {
                if (Helper.canBecomeVampire(player)) {
                    com.never_albert.vampirismadditions.heritage.HeritageManager.prepareForIndependentConversion(player);
                    de.teamlapen.vampirism.effects.SanguinareEffectInstance sang = new de.teamlapen.vampirism.effects.SanguinareEffectInstance(SANGUINARE_DURATION_TICKS);
                    if (!VampirismConfig.BALANCE.canCancelSanguinare.get()) {
                        sang.setCurativeItems(new java.util.ArrayList<>());
                    }
                    player.addEffect(sang);
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 60));
                } else {
                    if (Helper.isVampire(player)) {
                        player.displayClientMessage(Component.translatable("text.vampirism.already_vampire"), true);
                    } else {
                        player.displayClientMessage(Component.translatable("text.vampirism.immune_to")
                            .append(Component.translatable(ModEffects.SANGUINARE.get().getDescriptionId())), true);
                    }
                }
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.weak_vampire_fang.duration")
            .withStyle(ChatFormatting.GRAY));
    }
}
