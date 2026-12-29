package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Safely migrates legacy Vampirism heart_seeker_* and heart_striker_* swords from pre-addon saves (Forge 1.20.1).
 */
public class LegacySwordMigrationRecipe extends CustomRecipe {
    public LegacySwordMigrationRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Nullable
    public static ItemStack migrateLegacySword(ItemStack old) {
        if (old.isEmpty()) return null;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(old.getItem());
        if (id == null || !"vampirism".equals(id.getNamespace())) return null;

        Item replacement;
        int purity;
        switch (id.getPath()) {
            case "heart_seeker_normal" -> { replacement = ModItems.IRON_HEART_SEEKER.get(); purity = 0; }
            case "heart_seeker_enhanced" -> { replacement = ModItems.DIAMOND_HEART_SEEKER.get(); purity = 2; }
            case "heart_seeker_ultimate" -> { replacement = ModItems.NETHERITE_HEART_SEEKER.get(); purity = 4; }
            case "heart_striker_normal" -> { replacement = ModItems.IRON_HEART_STRIKER.get(); purity = 0; }
            case "heart_striker_enhanced" -> { replacement = ModItems.DIAMOND_HEART_STRIKER.get(); purity = 2; }
            case "heart_striker_ultimate" -> { replacement = ModItems.NETHERITE_HEART_STRIKER.get(); purity = 4; }
            default -> { return null; }
        }

        ItemStack result = PureLevel.pureBlood(replacement, purity);
        var enchants = EnchantmentHelper.getEnchantments(old);
        if (!enchants.isEmpty()) {
            EnchantmentHelper.setEnchantments(enchants, result);
        }
        if (old.hasCustomHoverName()) {
            result.setHoverName(old.getHoverName());
        }
        if (old.getBaseRepairCost() > 0) {
            result.setRepairCost(old.getBaseRepairCost());
        }
        if (old.isDamageableItem() && old.getMaxDamage() > 0 && result.isDamageableItem()) {
            float ratio = (float) old.getDamageValue() / (float) old.getMaxDamage();
            int newDamage = Math.min(result.getMaxDamage() - 1, Math.max(0, Math.round(ratio * result.getMaxDamage())));
            result.setDamageValue(newDamage);
        }
        return result;
    }

    public static void migratePlayerInventory(ServerPlayer player) {
        var inv = player.getInventory();
        boolean changed = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack migrated = migrateLegacySword(inv.getItem(i));
            if (migrated != null) {
                inv.setItem(i, migrated);
                changed = true;
            }
        }
        if (changed) {
            inv.setChanged();
        }
    }

    @Override
    public boolean matches(@NotNull CraftingContainer input, @NotNull Level level) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (!found.isEmpty()) return false;
            found = s;
        }
        return !found.isEmpty() && migrateLegacySword(found) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingContainer input, @NotNull RegistryAccess registries) {
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack migrated = migrateLegacySword(input.getItem(i));
            if (migrated != null) return migrated;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.LEGACY_SWORD_MIGRATION.get();
    }
}
