package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.item.PureLevel;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Safely migrates legacy Vampirism heart_seeker_* and heart_striker_* swords from pre-addon saves
 * into the new material-based swords while preserving enchantments, custom name, repair cost, and durability ratio.
 */
public class LegacySwordMigrationRecipe extends CustomRecipe {
    public LegacySwordMigrationRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Nullable
    public static ItemStack migrateLegacySword(ItemStack old) {
        if (old.isEmpty()) return null;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(old.getItem());
        if (!"vampirism".equals(id.getNamespace())) return null;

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
        if (old.has(DataComponents.ENCHANTMENTS)) {
            result.set(DataComponents.ENCHANTMENTS, old.get(DataComponents.ENCHANTMENTS));
        }
        if (old.has(DataComponents.CUSTOM_NAME)) {
            result.set(DataComponents.CUSTOM_NAME, old.get(DataComponents.CUSTOM_NAME));
        }
        if (old.has(DataComponents.REPAIR_COST)) {
            result.set(DataComponents.REPAIR_COST, old.get(DataComponents.REPAIR_COST));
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
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (!found.isEmpty()) return false;
            found = s;
        }
        return !found.isEmpty() && migrateLegacySword(found) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        for (int i = 0; i < input.size(); i++) {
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
