package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 ShatteredArmorItem (NeoForge 1.21.1).
 * Triggered on armor break ONLY for Hunters with the Near-Breach Reforging skill.
 * Replaces the armor piece in-place in its slot and repairs on an anvil with its exact repair material (+ diamond for netherite, leather fallback only if none).
 */
public class ShatteredArmorItem extends Item {
    private static final String TAG_ARMOR = "ShatteredArmor";

    public ShatteredArmorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean shatterOnBreak(ItemStack armor, @Nullable LivingEntity owner) {
        if (!(owner instanceof Player player) || !armor.isDamageableItem()) return false;
        if (!(armor.getItem() instanceof ArmorItem armorItem)) return false;
        if (armorItem.getEquipmentSlot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return false;
        if (!Helper.isHunter(player)) return false;
        boolean hasSkill = HunterPlayer.getOpt(player)
            .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.NEAR_BREACH_REFORGING.get()))
            .orElse(false);
        if (!hasSkill) return false;

        ItemStack shattered = shatter(armor, player.registryAccess());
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

    public static List<Item> getValidRecoveryItems(ItemStack shattered, HolderLookup.Provider registries) {
        ItemStack contained = getContained(shattered, registries);
        if (contained.isEmpty()) return List.of();
        Set<Item> items = new LinkedHashSet<>();
        if (contained.getItem() instanceof ArmorItem armorItem) {
            Ingredient repairIng = armorItem.getMaterial().value().repairIngredient().get();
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

    public static boolean isValidRepairMaterial(ItemStack shattered, ItemStack material, HolderLookup.Provider registries) {
        if (material.isEmpty()) return false;
        return getValidRecoveryItems(shattered, registries).contains(material.getItem());
    }

    public static ItemStack repair(ItemStack shattered, HolderLookup.Provider registries) {
        ItemStack armor = getContained(shattered, registries);
        if (armor.isEmpty() || !armor.isDamageableItem()) return armor;
        armor.setDamageValue(Math.max(0, armor.getDamageValue() - Math.max(1, armor.getMaxDamage() / 4)));
        return armor;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null && cd.copyTag().contains(TAG_ARMOR)) {
            var level = net.neoforged.fml.loading.FMLEnvironment.dist.isClient()
                ? com.never_albert.vampirismadditions.client.ClientHelper.getClientRegistryAccess()
                : null;
            if (level != null) {
                ItemStack contained = getContained(stack, level);
                if (!contained.isEmpty()) {
                    return contained.getHoverName();
                }
            }
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (context.registries() == null) return;
        ItemStack contained = getContained(stack, context.registries());
        if (contained.isEmpty()) return;
        tooltip.add(Component.translatable("tooltip.vampirism_additions.shattered_armor.desc").withStyle(ChatFormatting.DARK_GRAY));
        for (Item item : getValidRecoveryItems(stack, context.registries())) {
            tooltip.add(Component.literal("  ").append(item.getDescription().copy().withStyle(ChatFormatting.GRAY)));
        }
    }
}
