package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.api.items.IItemWithTier;
import de.teamlapen.vampirism.config.VampirismConfig;
import de.teamlapen.vampirism.items.VampireSwordItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Backport of Vampirism 2.0 material-based Heartseeker & Heartstriker swords (NeoForge 1.21.1).
 * Features:
 * - Four materials: Iron, Golden, Diamond, Netherite (fire-resistant).
 * - Unbreakable (no durability loss, matching Vampirism 2.0).
 * - Blood Purity level (0..5), upgradeable in the Blood Infuser: reduces blood charge usage and speeds up charging.
 */
public class MaterialVampireSwordItem extends VampireSwordItem implements IItemWithTier {
    public static final String TAG_PURITY = "VampireSwordPurity";
    public static final int MAX_PURITY = 5;

    // Heartseeker materials (faster attack speed, lower base damage)
    public static final VampireSwordMaterial SEEKER_IRON = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_IRON_TOOL, 500, -3.6F, 1.7F, 14,
        () -> Ingredient.of(de.teamlapen.vampirism.core.ModItems.BLOOD_INFUSED_IRON_INGOT.get()), 1.3F);
    public static final VampireSwordMaterial SEEKER_GOLD = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_GOLD_TOOL, 250, -3.2F, 1.2F, 22,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_GOLD_INGOT.get()), 1.45F);
    public static final VampireSwordMaterial SEEKER_DIAMOND = new VampireSwordMaterial(
        TIER.ENHANCED, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1750, -3.5F, 2.7F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_DIAMOND.get()), 1.4F);
    public static final VampireSwordMaterial SEEKER_NETHERITE = new VampireSwordMaterial(
        TIER.ULTIMATE, BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, -3.4F, 3.7F, 16,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_NETHERITE_INGOT.get()), 1.5F);

    // Heartstriker materials (heavier damage, slower base speed)
    public static final VampireSwordMaterial STRIKER_IRON = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_IRON_TOOL, 500, -3.9F, 3.2F, 14,
        () -> Ingredient.of(de.teamlapen.vampirism.core.ModItems.BLOOD_INFUSED_IRON_INGOT.get()), 1.25F);
    public static final VampireSwordMaterial STRIKER_GOLD = new VampireSwordMaterial(
        TIER.NORMAL, BlockTags.INCORRECT_FOR_GOLD_TOOL, 250, -3.5F, 2.5F, 22,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_GOLD_INGOT.get()), 1.4F);
    public static final VampireSwordMaterial STRIKER_DIAMOND = new VampireSwordMaterial(
        TIER.ENHANCED, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1750, -3.9F, 5.2F, 14,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_DIAMOND.get()), 1.3F);
    public static final VampireSwordMaterial STRIKER_NETHERITE = new VampireSwordMaterial(
        TIER.ULTIMATE, BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, -3.9F, 7.2F, 16,
        () -> Ingredient.of(ModItems.BLOOD_INFUSED_NETHERITE_INGOT.get()), 1.35F);

    private final TIER vampirismTier;
    private final boolean striker;

    public MaterialVampireSwordItem(VampireSwordMaterial material, boolean striker, boolean fireResistant) {
        super(material, 3, fireResistant ? new Item.Properties().fireResistant() : new Item.Properties());
        this.vampirismTier = material.getTier();
        this.striker = striker;
    }

    public static int getPurity(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return 0;
        return Math.max(0, Math.min(MAX_PURITY, cd.copyTag().getInt(TAG_PURITY)));
    }

    public static void setPurity(ItemStack stack, int purity) {
        int clamped = Math.max(0, Math.min(MAX_PURITY, purity));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_PURITY, clamped));
    }

    @Override
    public TIER getVampirismTier() {
        return this.vampirismTier;
    }

    // Unbreakable like Vampirism 2.0 vampire swords
    @Override
    public boolean isDamageable(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public void setDamage(@NotNull ItemStack stack, int damage) {
        // No durability loss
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
        this.addTierInformation(tooltip);
        int purity = getPurity(stack);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.sword_purity", purity, MAX_PURITY)
            .withStyle(purity > 0 ? ChatFormatting.DARK_RED : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.sword_unbreakable")
            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
