package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.items.crossbow.VampirismCrossbowItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dual Wielding hunter skill support (NeoForge 1.21.1):
 * If the mainhand Hunter Crossbow is already charged and the offhand holds an uncharged Hunter Crossbow
 * with available ammunition, right-clicking charges the offhand crossbow instead of immediately firing.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$chargeOffhandCrossbow(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!((Object) this instanceof VampirismCrossbowItem)) return;
        ItemStack stack = player.getItemInHand(hand);
        if (CrossbowItem.isCharged(stack) && !player.isUsingItem()) {
            boolean hasDual = HunterPlayer.getOpt(player)
                .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.DUAL_WIELDING.get()))
                .orElse(false);
            if (!hasDual) return;
            InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(otherHand);
            if (otherStack.getItem() instanceof VampirismCrossbowItem && !CrossbowItem.isCharged(otherStack) && !player.getProjectile(otherStack).isEmpty()) {
                player.startUsingItem(otherHand);
                cir.setReturnValue(InteractionResultHolder.consume(stack));
            }
        }
    }
}
