package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Shattered Armor (Forge 1.20.1).
 */
public class ShatteredArmorItem extends Item {
    private static final String TAG_ARMOR = "ShatteredArmor";

    public ShatteredArmorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack shatter(ItemStack armor) {
        ItemStack broken = armor.copy();
        broken.setCount(1);
        if (broken.isDamageableItem()) {
            broken.setDamageValue(broken.getMaxDamage());
        }
        ItemStack shattered = new ItemStack(ModItems.SHATTERED_ARMOR.get());
        shattered.getOrCreateTag().put(TAG_ARMOR, broken.save(new CompoundTag()));
        return shattered;
    }

    public static ItemStack getContained(ItemStack shattered) {
        CompoundTag tag = shattered.getTag();
        if (tag == null || !tag.contains(TAG_ARMOR)) return ItemStack.EMPTY;
        return ItemStack.of(tag.getCompound(TAG_ARMOR));
    }

    public static boolean isValidRepairMaterial(ItemStack shattered, ItemStack material) {
        ItemStack contained = getContained(shattered);
        if (contained.isEmpty() || material.isEmpty()) return false;
        if (contained.getItem() instanceof ArmorItem armorItem) {
            if (armorItem.isValidRepairItem(contained, material)) return true;
        }
        return material.is(Items.IRON_INGOT) || material.is(Items.DIAMOND) || material.is(Items.NETHERITE_INGOT) || material.is(Items.LEATHER);
    }

    public static ItemStack repair(ItemStack shattered) {
        ItemStack armor = getContained(shattered);
        if (armor.isEmpty()) return ItemStack.EMPTY;
        if (armor.isDamageableItem()) {
            armor.setDamageValue(Math.max(0, armor.getMaxDamage() - Math.max(1, armor.getMaxDamage() / 4)));
        }
        return armor;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ItemStack contained = getContained(stack);
        if (!contained.isEmpty()) {
            tooltip.add(contained.getHoverName().copy().withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.vampirism_additions.shattered_armor")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
