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
 * - PureLevel (0..5, I..VI / Sovereign) upgradeable in Blood Infuser: lowers blood usage and speeds up charging.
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
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        float before = getChargePercentage(stack);
        boolean res = super.hurtEnemy(stack, target, attacker);
        int purity = getPurity(stack);
        if (purity > 0) {
            float after = getChargePercentage(stack);
            float spent = before - after;
            if (spent > 0.0F) {
                float refund = spent * (purity * 0.08F);
                setCharged(stack, Math.min(1.0F, after + refund));
            }
        }
        return res;
    }

    @Override
    protected float getChargeUsage() {
        double base = (VampirismConfig.BALANCE.vampireSwordBloodUsageFactor.get() / 100.0D)
            * (this.vampirismTier.ordinal() + 2) / 2.0D;
        return (float) (this.striker ? base * 1.15D : base);
    }

    @Override
    protected float getChargingFactor(@NotNull ItemStack stack) {
        double base = VampirismConfig.BALANCE.vampireSwordChargingFactor.get()
            * 2.0D / (this.vampirismTier.ordinal() + 2.0D);
        float purityBonus = 1.0F + getPurity(stack) * 0.12F;
        return (float) base * purityBonus;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PureLevel pl = stack.getOrDefault(ModDataComponents.PURE_LEVEL.get(), PureLevel.LOW);
        if (pl.level() >= 0) {
            tooltip.add(pl.getPurityTooltip());
        }
        super.appendHoverText(stack, context, tooltip, flag);
        if (!this.striker && flag.hasShiftDown()) {
            float effUsage = getChargeUsage() * (1.0F - getPurity(stack) * 0.08F);
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heart_seeker.consume", String.format("%.2f", effUsage)));
        }
    }
}
