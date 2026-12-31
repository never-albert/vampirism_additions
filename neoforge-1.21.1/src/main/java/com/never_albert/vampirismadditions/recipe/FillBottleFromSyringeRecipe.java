package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.items.BloodBottleItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 1:1 backport of Vampirism 26.1.2 FillBottleFromSyringeRecipe (NeoForge 1.21.1).
 * Combine a Glass Bottle or partially filled Blood Bottle with 1..N Blood Syringes
 * to pour blood directly into the bottle (returning Empty Syringes as crafting remainders).
 */
public class FillBottleFromSyringeRecipe extends CustomRecipe {
    public FillBottleFromSyringeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        ItemStack bottle = ItemStack.EMPTY;
        int syringes = 0;

        for (int i = 0; i < input.size(); i++) {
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
        int blood = getBottleBlood(bottle);
        return blood + syringes <= BloodBottleItem.AMOUNT;
    }

    private static int getBottleBlood(ItemStack bottle) {
        if (!(bottle.getItem() instanceof BloodBottleItem)) return 0;
        return bottle.getOrDefault(de.teamlapen.vampirism.core.ModDataComponents.BOTTLE_BLOOD,
            de.teamlapen.vampirism.items.component.BottleBlood.EMPTY).blood();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        ItemStack bottle = ItemStack.EMPTY;
        int syringes = 0;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof BloodBottleItem || stack.is(Items.GLASS_BOTTLE)) {
                bottle = stack;
            } else if (stack.is(ModItems.SYRINGE_BLOOD.get())) {
                syringes++;
            }
        }

        int blood = getBottleBlood(bottle);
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
