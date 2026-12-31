package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 1 Potion + 4 Empty Syringes -> 4 Serum Injections (returns Glass Bottle, Forge 1.20.1).
 */
public class SerumFromPotionRecipe extends CustomRecipe {
    public SerumFromPotionRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(@NotNull CraftingContainer container, @NotNull Level level) {
        int potionCount = 0;
        int syringeCount = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.POTION)) {
                if (PotionUtils.getMobEffects(stack).isEmpty()) return false;
                if (com.never_albert.vampirismadditions.item.SerumInjectionItem.isBlockedPotion(PotionUtils.getPotion(stack))) {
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
    public @NotNull ItemStack assemble(@NotNull CraftingContainer container, @NotNull RegistryAccess registries) {
        ItemStack potionStack = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.is(Items.POTION)) {
                potionStack = stack;
                break;
            }
        }
        if (potionStack.isEmpty() || PotionUtils.getMobEffects(potionStack).isEmpty()) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(ModItems.SERUM_INJECTION.get(), 4);
        if (potionStack.hasTag()) {
            result.setTag(potionStack.getTag().copy());
        }
        return result;
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingContainer container) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(Items.POTION)) {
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
