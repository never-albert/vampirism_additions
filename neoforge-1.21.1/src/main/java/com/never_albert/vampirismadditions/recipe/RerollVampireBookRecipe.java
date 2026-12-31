package com.never_albert.vampirismadditions.recipe;

import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.core.ModItems;
import de.teamlapen.vampirism.items.component.VampireBookContents;
import de.teamlapen.vampirism.util.VampireBookManager;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 1:1 backport of Vampirism 26.1.2 RerollVampireBookRecipe (NeoForge 1.21.1).
 * Place 1 empty Vampire Book alone, OR any Vampire Book + 1 Paper, to reroll into a random Vampire Book.
 */
public class RerollVampireBookRecipe extends CustomRecipe {
    private static final RandomSource RANDOM = RandomSource.create();

    public RerollVampireBookRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        ItemStack book = ItemStack.EMPTY;
        int papers = 0;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(ModItems.VAMPIRE_BOOK.get())) {
                if (!book.isEmpty()) return false;
                book = stack;
            } else if (stack.is(Items.PAPER)) {
                papers++;
            } else {
                return false;
            }
        }
        if (book.isEmpty() || papers > 1) return false;
        VampireBookContents contents = VampireBookContents.get(book);
        boolean isEmptyBook = contents == null || contents.id() == null || contents.id().isEmpty() || VampireBookManager.OLD_ID.equals(contents.id());
        return (isEmptyBook && papers == 0) || papers == 1;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        return VampireBookManager.getInstance().getRandomBookItem(RANDOM);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.REROLL_VAMPIRE_BOOK.get();
    }
}
