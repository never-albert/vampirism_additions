package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.item.QuarrelPouchItem;
import com.never_albert.vampirismadditions.registry.ModEnchantments;
import com.never_albert.vampirismadditions.util.IPrecisionArrow;
import de.teamlapen.vampirism.api.items.IVampirismCrossbowArrow;
import de.teamlapen.vampirism.items.crossbow.TechCrossbowItem;
import de.teamlapen.vampirism.items.crossbow.VampirismCrossbowItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * 1:1 backport of Vampirism 26.1.2 HunterCrossbowItem / Precision mechanics (Forge 1.20.1).
 */
@Mixin(value = VampirismCrossbowItem.class, remap = false)
public abstract class VampirismCrossbowItemMixin {
    @Unique
    private static final float ACCURACY_PER_PRECISION_LEVEL = 0.3F;
    @Unique
    private static final float GRAVITY_PER_PRECISION_LEVEL = 0.133F;

    @Shadow
    public abstract Optional<Item> getAmmunition(ItemStack stack);

    @Shadow
    protected abstract boolean canBeInfinit(ItemStack stack);

    @Shadow
    protected abstract boolean isInfinit(ItemStack stack);

    @Inject(method = "getSupportedProjectiles(Lnet/minecraft/world/item/ItemStack;)Ljava/util/function/Predicate;", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$allowQuarrelPouch(ItemStack crossbow, CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        if ((Object) this instanceof TechCrossbowItem) return;
        Predicate<ItemStack> original = cir.getReturnValue();
        Item selected = this.getAmmunition(crossbow).orElse(null);
        cir.setReturnValue(original.or(candidate ->
            candidate.getItem() instanceof QuarrelPouchItem && QuarrelPouchItem.hasMatchingQuarrel(candidate, selected)
        ));
    }

    @ModifyVariable(
        method = "loadProjectileMod(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;ZZ)Z",
        at = @At("HEAD"),
        ordinal = 1,
        argsOnly = true
    )
    private ItemStack vampirismAdditions$extractFromPouch(ItemStack projectile, LivingEntity shooter, ItemStack crossbow, ItemStack origProjectile, boolean hasAmmo, boolean isCreative) {
        if (projectile.getItem() instanceof QuarrelPouchItem) {
            Item selected = this.getAmmunition(crossbow).orElse(null);
            ItemStack peek = QuarrelPouchItem.peekMatching(projectile, selected);
            if (peek.isEmpty()) return ItemStack.EMPTY;
            boolean infinite = isCreative || (this.canBeInfinit(crossbow) && this.isInfinit(crossbow)
                && peek.getItem() instanceof IVampirismCrossbowArrow<?> arrow && arrow.isCanBeInfinite());
            return infinite ? peek : QuarrelPouchItem.extractMatching(projectile, selected);
        }
        return projectile;
    }

    @ModifyVariable(
        method = "shootProjectileMod(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;FZFF)V",
        at = @At("HEAD"),
        ordinal = 2,
        argsOnly = true
    )
    private float vampirismAdditions$applyPrecisionInaccuracy(float inaccuracy, Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, ItemStack projectile, float pitch, boolean isCreative, float velocity, float origInaccuracy) {
        int precision = EnchantmentHelper.getItemEnchantmentLevel(ModEnchantments.PRECISION.get(), crossbow);
        if (precision <= 0) return inaccuracy;
        float factor = Math.max(0.1F, 1.0F - ACCURACY_PER_PRECISION_LEVEL * precision);
        return inaccuracy * factor;
    }

    @Inject(
        method = "modifyArrow(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/projectile/AbstractArrow;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
        at = @At("RETURN")
    )
    private void vampirismAdditions$applyPrecisionGravity(ItemStack crossbow, AbstractArrow arrow, CallbackInfoReturnable<AbstractArrow> cir) {
        AbstractArrow out = cir.getReturnValue();
        if (out instanceof IPrecisionArrow precisionArrow) {
            int precision = EnchantmentHelper.getItemEnchantmentLevel(ModEnchantments.PRECISION.get(), crossbow);
            if (precision > 0) {
                float gravityFactor = Math.max(0.1F, 1.0F - GRAVITY_PER_PRECISION_LEVEL * precision);
                precisionArrow.vampirismAdditions$setGravityFactor(gravityFactor);
            }
        }
    }
}
