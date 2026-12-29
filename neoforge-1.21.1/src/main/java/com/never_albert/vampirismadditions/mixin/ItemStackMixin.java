package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.item.ShatteredArmorItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * 1:1 backport of Vampirism 26.1.2 ItemStackMixin (NeoForge 1.21.1):
 * Intercepts armor break in ItemStack.hurtAndBreak and replaces in-place with ShatteredArmorItem
 * when the wearer has the Near-Breach Reforging hunter skill.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(
        method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"),
        cancellable = true
    )
    private void vampirismAdditions$shatterInsteadOfBreaking(int amount, ServerLevel level, LivingEntity entity, Consumer<Item> onBreak, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (ShatteredArmorItem.shatterOnBreak(self, entity)) {
            onBreak.accept(self.getItem());
            self.setCount(0);
            ci.cancel();
        }
    }
}
