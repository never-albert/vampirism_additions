package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 1 Potion + 4 Empty Syringes -> 4 Serum Injections (returns Glass Bottle).
 */
public class SerumFromPotionRecipe extends CustomRecipe {
    public SerumFromPotionRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        int potionCount = 0;
        int syringeCount = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.POTION)) {
                PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                if (!contents.hasEffects()) return false;
                if (contents.potion().map(com.never_albert.vampirismadditions.item.SerumInjectionItem::isBlockedPotion).orElse(false)) {
                    return false;
                }
                potionCount++;
            } else if (stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_EMPTY.get())
                || stack.is(ModItems.SYRINGE_EMPTY.get())) {
                syringeCount++;
            } else {
                return false;
            }
        }
        return potionCount == 1 && syringeCount == 4;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        PotionContents contents = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(Items.POTION)) {
                contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                break;
            }
        }
        if (contents == null || !contents.hasEffects()) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(ModItems.SERUM_INJECTION.get(), 4);
        result.set(DataComponents.POTION_CONTENTS, contents);
        return result;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).is(Items.POTION)) {
                remaining.set(i, new ItemStack(Items.GLASS_BOTTLE));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 5;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.SERUM_FROM_POTION.get();
    }
}
