package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModDataComponents;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.api.items.IItemWithTier;
import de.teamlapen.vampirism.config.VampirismConfig;
import de.teamlapen.vampirism.items.VampireSwordItem;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 material-based Heartseeker & Heartstriker swords (NeoForge 1.21.1).
 * - Iron, Diamond, Netherite (fire-resistant).
 * - Unbreakable (no durability, no Unbreaking/Mending).
 * - PureLevel (0..5, I..VI / Sovereign): scales charged attack damage, knockback resistance,
 *   entity interaction range, sweeping damage ratio, blood charge usage, and charging speed.
 */
public class MaterialVampireSwordItem extends VampireSwordItem implements IItemWithTier {
    // Heartseeker materials (exact 26.1.2 stats)
    public static final VampireSwordMaterial SEEKER_IRON = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_IRON_TOOL, 500, -3.6F, 1.7F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_IRON_INGOT.get()), 1.3F);
    public static final VampireSwordMaterial SEEKER_DIAMOND = new VampireSwordMaterial(
        TIER.ENHANCED, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1750, -3.5F, 2.7F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_DIAMOND.get()), 1.4F);
    public static final VampireSwordMaterial SEEKER_NETHERITE = new VampireSwordMaterial(
        TIER.ULTIMATE, BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, -3.4F, 3.7F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_NETHERITE_INGOT.get()), 1.5F);

    // Heartstriker materials (exact 26.1.2 stats)
    public static final VampireSwordMaterial STRIKER_IRON = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_IRON_TOOL, 500, -3.9F, 3.2F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_IRON_INGOT.get()), 1.25F);
    public static final VampireSwordMaterial STRIKER_DIAMOND = new VampireSwordMaterial(
        TIER.ENHANCED, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1750, -3.9F, 5.2F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_DIAMOND.get()), 1.3F);
    public static final VampireSwordMaterial STRIKER_NETHERITE = new VampireSwordMaterial(
        TIER.ULTIMATE, BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, -3.9F, 7.2F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_NETHERITE_INGOT.get()), 1.35F);

    private final TIER vampirismTier;
    private final boolean striker;

    public MaterialVampireSwordItem(VampireSwordMaterial material, boolean striker, boolean fireResistant) {
        super(material, 3, buildProps(fireResistant));
        this.vampirismTier = material.getTier();
        this.striker = striker;
    }

    private static Item.Properties buildProps(boolean fireResistant) {
        Item.Properties p = new Item.Properties().component(ModDataComponents.PURE_LEVEL.get(), PureLevel.LOW);
        return fireResistant ? p.fireResistant() : p;
    }

    public static int getPurity(ItemStack stack) {
        return Math.max(0, PureLevel.getLevel(stack));
    }

    public static void setPurity(ItemStack stack, int purity) {
        PureLevel.pureBlood(stack, Math.max(0, Math.min(5, purity)));
    }

    @Override
    public TIER getVampirismTier() {
        return this.vampirismTier;
    }

    @Override
    public boolean isDamageable(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public void setDamage(@NotNull ItemStack stack, int damage) {}

    @Override
    public boolean supportsEnchantment(@NotNull ItemStack stack, @NotNull Holder<Enchantment> enchantment) {
        var effects = enchantment.value().effects();
        if (effects.has(EnchantmentEffectComponents.ITEM_DAMAGE) || effects.has(EnchantmentEffectComponents.REPAIR_WITH_XP)) {
            return false;
        }
        return super.supportsEnchantment(stack, enchantment);
    }

    @Override
    protected float getAttackDamageModifier(@NotNull ItemStack stack) {
        if (getChargePercentage(stack) > 0.0F) {
            float base = 0.8F;
            base += switch (getPurity(stack)) {
                case 2 -> 0.25F;
                case 3 -> 0.5F;
                case 4 -> 1.0F;
                case 5 -> 1.5F;
                default -> 0.0F;
            };
            return base;
        }
        return 0.0F;
    }

    public float getPurityKnockbackResistanceModifier(ItemStack stack) {
        return switch (getPurity(stack)) {
            case 1 -> 0.05F;
            case 2 -> 0.10F;
            case 3 -> 0.15F;
            case 4 -> 0.20F;
            case 5 -> 0.25F;
            default -> 0.0F;
        };
    }

    public float getPurityInteractionRangeModifier(ItemStack stack) {
        return switch (getPurity(stack)) {
            case 4 -> 0.25F;
            case 5 -> 0.50F;
            default -> 0.0F;
        };
    }

    public float getSweepingDamageModifier(ItemStack stack) {
        return switch (getPurity(stack)) {
            case 3 -> 0.0625F;
            case 4 -> 0.125F;
            case 5 -> 0.25F;
            default -> 0.0F;
        };
    }

    public float getPurityChargeUsageModifier(ItemStack stack) {
        return switch (getPurity(stack)) {
            case 0 -> 1.0F;
            case 1 -> 0.9F;
            case 2 -> 0.8F;
            case 3 -> 0.6F;
            case 4 -> 0.4F;
            default -> 0.1F;
        };
    }

    public float getPurityChargeSpeedModifier(ItemStack stack) {
        return switch (getPurity(stack)) {
            case 0 -> 1.0F;
            case 1 -> 1.2F;
            case 2 -> 1.4F;
            case 3 -> 1.6F;
            case 4 -> 2.0F;
            default -> 2.5F;
        };
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        float before = getChargePercentage(stack);
        boolean res = super.hurtEnemy(stack, target, attacker);
        if (before > 0.0F) {
            float effectiveUsage = getChargeUsage() * getPurityChargeUsageModifier(stack);
            setCharged(stack, Math.max(0.0F, Math.min(1.0F, before - effectiveUsage)));
        }
        return res;
    }

    @Override
    protected float getChargeUsage() {
        return (float) ((VampirismConfig.BALANCE.vampireSwordBloodUsageFactor.get() / 100.0D)
            * (this.vampirismTier.ordinal() + 2) / 2.0D);
    }

    @Override
    protected float getChargingFactor(@NotNull ItemStack stack) {
        double base = VampirismConfig.BALANCE.vampireSwordChargingFactor.get()
            * 2.0D / (this.vampirismTier.ordinal() + 2.0D);
        return (float) base * getPurityChargeSpeedModifier(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PureLevel pl = stack.getOrDefault(ModDataComponents.PURE_LEVEL.get(), PureLevel.LOW);
        if (pl.level() >= 0) {
            tooltip.add(pl.getPurityTooltip());
        }
        super.appendHoverText(stack, context, tooltip, flag);
        if (flag.hasAltDown()) {
            float effUsage = getChargeUsage() * getPurityChargeUsageModifier(stack);
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heart_seeker.consume", String.format("%.2f", effUsage)));
        }
    }
}
