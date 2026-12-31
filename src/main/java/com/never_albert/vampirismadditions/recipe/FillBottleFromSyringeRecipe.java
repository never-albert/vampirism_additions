package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.items.BloodBottleItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 1:1 backport of Vampirism 26.1.2 FillBottleFromSyringeRecipe (Forge 1.20.1).
 */
public class FillBottleFromSyringeRecipe extends CustomRecipe {
    public FillBottleFromSyringeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(@NotNull CraftingContainer input, @NotNull Level level) {
        ItemStack bottle = ItemStack.EMPTY;
        int syringes = 0;

        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;

            if (stack.getItem() instanceof BloodBottleItem || stack.is(Items.GLASS_BOTTLE)) {
                if (!bottle.isEmpty()) return false;
                bottle = stack;
            } else if (stack.is(ModItems.SYRINGE_BLOOD.get())) {
                syringes++;
            } else {
                return false;
            }
        }

        if (syringes == 0 || bottle.isEmpty()) return false;
        int blood = (bottle.getItem() instanceof BloodBottleItem) ? bottle.getDamageValue() : 0;
        return blood + syringes <= BloodBottleItem.AMOUNT;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingContainer input, @NotNull RegistryAccess registries) {
        ItemStack bottle = ItemStack.EMPTY;
        int syringes = 0;

        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof BloodBottleItem || stack.is(Items.GLASS_BOTTLE)) {
                bottle = stack;
            } else if (stack.is(ModItems.SYRINGE_BLOOD.get())) {
                syringes++;
            }
        }

        int blood = (bottle.getItem() instanceof BloodBottleItem) ? bottle.getDamageValue() : 0;
        return BloodBottleItem.getStackWithDamage(Math.min(BloodBottleItem.AMOUNT, blood + syringes));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.FILL_BOTTLE_FROM_SYRINGE.get();
    }
}
