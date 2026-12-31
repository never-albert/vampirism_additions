package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.QuarrelClipItem;
import com.never_albert.vampirismadditions.item.QuarrelPouchItem;
import com.never_albert.vampirismadditions.util.IPrecisionArrow;
import de.teamlapen.vampirism.items.crossbow.TechCrossbowItem;
import de.teamlapen.vampirism.items.crossbow.VampirismCrossbowItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 1:1 backport of Vampirism 26.1.2 HunterCrossbowItem / TechCrossbowItem mechanics (NeoForge 1.21.1):
 * - Non-tech crossbows load directly from QuarrelPouchItem in inventory (respecting selected ammo).
 * - Tech crossbows load QuarrelClipItem / HeavyQuarrelClipItem (16 / 8 bolts) consuming 1 clip in survival.
 * - Precision enchantment reduces inaccuracy by 30%/lvl (min 0.1) and arrow gravity by 13.3%/lvl (min 0.1).
 */
@Mixin(value = VampirismCrossbowItem.class, remap = false)
public abstract class VampirismCrossbowItemMixin {
    @Unique
    private static final float ACCURACY_PER_PRECISION_LEVEL = 0.3F;
    @Unique
    private static final float GRAVITY_PER_PRECISION_LEVEL = 0.133F;
    @Unique
    private static final ResourceKey<Enchantment> PRECISION_KEY = ResourceKey.create(
        Registries.ENCHANTMENT,
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "precision")
    );

    @Shadow
    public abstract Optional<Item> getAmmunition(ItemStack stack);

    @Unique
    private static int getPrecisionLevel(ItemStack stack, Level level) {
        if (stack.isEmpty() || level == null) return 0;
        var lookup = level.registryAccess().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) return 0;
        var holder = lookup.get().get(PRECISION_KEY);
        return holder.map(stack::getEnchantmentLevel).orElse(0);
    }

    @Inject(method = "getSupportedProjectiles(Lnet/minecraft/world/item/ItemStack;)Ljava/util/function/Predicate;", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$allowQuarrelPouch(ItemStack crossbow, CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        if ((Object) this instanceof TechCrossbowItem) return;
        Predicate<ItemStack> original = cir.getReturnValue();
        Item selected = this.getAmmunition(crossbow).orElse(null);
        cir.setReturnValue(original.or(candidate ->
            candidate.getItem() instanceof QuarrelPouchItem && QuarrelPouchItem.hasMatchingQuarrel(candidate, selected)
        ));
    }

    @Inject(method = "getLoadingProjectiles(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$loadFromClipOrPouch(ItemStack crossbow, ItemStack projectile, LivingEntity shooter, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (projectile.getItem() instanceof QuarrelClipItem clip) {
            if (!shooter.hasInfiniteMaterials()) {
                projectile.shrink(1);
            }
            cir.setReturnValue(new ArrayList<>(clip.createAmmoList()));
            return;
        }
        if (projectile.getItem() instanceof QuarrelPouchItem) {
            Item selected = this.getAmmunition(crossbow).orElse(null);
            ItemStack bolt = shooter.hasInfiniteMaterials()
                ? QuarrelPouchItem.peekMatching(projectile, selected, shooter.level().registryAccess())
                : QuarrelPouchItem.extractMatching(projectile, selected, shooter.level().registryAccess());
            cir.setReturnValue(bolt.isEmpty() ? List.of() : List.of(bolt));
        }
    }

    @ModifyVariable(
        method = "performShooting(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FFLnet/minecraft/world/entity/LivingEntity;)V",
        at = @At("HEAD"),
        ordinal = 1,
        argsOnly = true
    )
    private float vampirismAdditions$applyPrecisionInaccuracy(float inaccuracy, Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, float velocity, float origInaccuracy, LivingEntity target) {
        int precision = getPrecisionLevel(crossbow, level);
        if (precision <= 0) return inaccuracy;
        float factor = Math.max(0.1F, 1.0F - ACCURACY_PER_PRECISION_LEVEL * precision);
        return inaccuracy * factor;
    }

    @Inject(
        method = "performShooting(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FFLnet/minecraft/world/entity/LivingEntity;)V",
        at = @At("TAIL")
    )
    private void vampirismAdditions$dualWieldOffhandFire(Level level, LivingEntity shooter, InteractionHand hand, ItemStack crossbow, float velocity, float inaccuracy, LivingEntity target, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (hand != InteractionHand.MAIN_HAND || level.isClientSide()) return;
        if (!(shooter instanceof net.minecraft.world.entity.player.Player player)) return;
        boolean hasDual = de.teamlapen.vampirism.entity.player.hunter.HunterPlayer.getOpt(player)
            .map(hp -> hp.getSkillHandler().isSkillEnabled(com.never_albert.vampirismadditions.registry.ModSkills.DUAL_WIELDING.get()))
            .orElse(false);
        if (!hasDual) return;
        ItemStack otherStack = shooter.getItemInHand(InteractionHand.OFF_HAND);
        if (otherStack.getItem() instanceof VampirismCrossbowItem otherCrossbow
            && net.minecraft.world.item.CrossbowItem.isCharged(otherStack)) {
            otherCrossbow.performShooting(level, shooter, InteractionHand.OFF_HAND, otherStack, velocity, inaccuracy, target);
        }
    }

    @Inject(
        method = "customArrow(Lnet/minecraft/world/entity/projectile/AbstractArrow;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
        at = @At("RETURN")
    )
    private void vampirismAdditions$applyPrecisionGravity(AbstractArrow arrow, ItemStack stackA, ItemStack stackB, CallbackInfoReturnable<AbstractArrow> cir) {
        AbstractArrow out = cir.getReturnValue();
        if (out instanceof IPrecisionArrow precisionArrow) {
            int precision = Math.max(getPrecisionLevel(stackA, out.level()), getPrecisionLevel(stackB, out.level()));
            if (precision > 0) {
                float gravityFactor = Math.max(0.1F, 1.0F - GRAVITY_PER_PRECISION_LEVEL * precision);
                precisionArrow.vampirismAdditions$setGravityFactor(gravityFactor);
            }
        }
    }
}
