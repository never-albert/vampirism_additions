package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 ShatteredArmorItem (Forge 1.20.1).
 */
public class ShatteredArmorItem extends Item {
    private static final String TAG_ARMOR = "ShatteredArmor";

    public ShatteredArmorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean shatterOnBreak(ItemStack armor, @Nullable LivingEntity owner) {
        if (!(owner instanceof Player player) || !armor.isDamageableItem()) return false;
        if (!(armor.getItem() instanceof ArmorItem armorItem)) return false;
        if (armorItem.getEquipmentSlot().getType() != EquipmentSlot.Type.ARMOR) return false;
        if (!Helper.isHunter(player)) return false;
        boolean hasSkill = HunterPlayer.getOpt(player)
            .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.NEAR_BREACH_REFORGING.get()))
            .orElse(false);
        if (!hasSkill) return false;

        ItemStack shattered = shatter(armor);
        return replace(player, armor, shattered);
    }

    private static boolean replace(Player player, ItemStack armor, ItemStack shattered) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (player.getItemBySlot(slot) == armor) {
                player.setItemSlot(slot, shattered);
                return true;
            }
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == armor) {
                inventory.setItem(i, shattered);
                return true;
            }
        }
        inventory.placeItemBackInInventory(shattered);
        return true;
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

    public static List<Item> getValidRecoveryItems(ItemStack shattered) {
        ItemStack contained = getContained(shattered);
        if (contained.isEmpty()) return List.of();
        Set<Item> items = new LinkedHashSet<>();
        if (contained.getItem() instanceof ArmorItem armorItem) {
            Ingredient repairIng = armorItem.getMaterial().getRepairIngredient();
            for (ItemStack s : repairIng.getItems()) {
                if (!s.isEmpty()) items.add(s.getItem());
            }
        }
        if (items.contains(Items.NETHERITE_INGOT)) {
            items.add(Items.DIAMOND);
        }
        if (items.isEmpty()) {
            items.add(Items.LEATHER);
        }
        return new ArrayList<>(items);
    }

    public static boolean isValidRepairMaterial(ItemStack shattered, ItemStack material) {
        if (material.isEmpty()) return false;
        return getValidRecoveryItems(shattered).contains(material.getItem());
    }

    public static ItemStack repair(ItemStack shattered) {
        ItemStack armor = getContained(shattered);
        if (armor.isEmpty() || !armor.isDamageableItem()) return armor;
        armor.setDamageValue(Math.max(0, armor.getDamageValue() - Math.max(1, armor.getMaxDamage() / 4)));
        return armor;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        ItemStack contained = getContained(stack);
        if (!contained.isEmpty()) {
            return contained.getHoverName();
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ItemStack contained = getContained(stack);
        if (contained.isEmpty()) return;
        tooltip.add(Component.translatable("tooltip.vampirism_additions.shattered_armor.desc").withStyle(ChatFormatting.DARK_GRAY));
        for (Item item : getValidRecoveryItems(stack)) {
            tooltip.add(Component.literal("  ").append(item.getDescription().copy().withStyle(ChatFormatting.GRAY)));
        }
    }
}
