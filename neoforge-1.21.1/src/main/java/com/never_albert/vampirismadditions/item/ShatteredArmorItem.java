package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Shattered Armor (NeoForge 1.21.1).
 * Saves worn armor before breaking so it can be restored on an anvil with its repair material.
 */
public class ShatteredArmorItem extends Item {
    private static final String TAG_ARMOR = "ShatteredArmor";

    public ShatteredArmorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack shatter(ItemStack armor, HolderLookup.Provider registries) {
        ItemStack broken = armor.copy();
        broken.setCount(1);
        if (broken.isDamageableItem()) {
            broken.setDamageValue(broken.getMaxDamage());
        }
        ItemStack shattered = new ItemStack(ModItems.SHATTERED_ARMOR.get());
        CustomData.update(DataComponents.CUSTOM_DATA, shattered, tag -> tag.put(TAG_ARMOR, broken.save(registries)));
        return shattered;
    }

    public static ItemStack getContained(ItemStack shattered, HolderLookup.Provider registries) {
        CustomData cd = shattered.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return ItemStack.EMPTY;
        CompoundTag tag = cd.copyTag();
        if (!tag.contains(TAG_ARMOR)) return ItemStack.EMPTY;
        return ItemStack.parseOptional(registries, tag.getCompound(TAG_ARMOR));
    }

    public static boolean isValidRepairMaterial(ItemStack shattered, ItemStack material, HolderLookup.Provider registries) {
        ItemStack contained = getContained(shattered, registries);
        if (contained.isEmpty() || material.isEmpty()) return false;
        if (contained.getItem() instanceof ArmorItem armorItem) {
            if (armorItem.isValidRepairItem(contained, material)) return true;
        }
        return material.is(Items.IRON_INGOT) || material.is(Items.DIAMOND) || material.is(Items.NETHERITE_INGOT) || material.is(Items.LEATHER);
    }

    public static ItemStack repair(ItemStack shattered, HolderLookup.Provider registries) {
        ItemStack armor = getContained(shattered, registries);
        if (armor.isEmpty()) return ItemStack.EMPTY;
        if (armor.isDamageableItem()) {
            armor.setDamageValue(Math.max(0, armor.getMaxDamage() - Math.max(1, armor.getMaxDamage() / 4)));
        }
        return armor;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (context.registries() != null) {
            ItemStack contained = getContained(stack, context.registries());
            if (!contained.isEmpty()) {
                tooltip.add(contained.getHoverName().copy().withStyle(ChatFormatting.RED));
            }
        }
        tooltip.add(Component.translatable("tooltip.vampirism_additions.shattered_armor")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
