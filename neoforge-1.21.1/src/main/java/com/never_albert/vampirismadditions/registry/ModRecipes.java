package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.recipe.InfuserRecipe;
import com.never_albert.vampirismadditions.recipe.SerumFromPotionRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SerumFromPotionRecipe>> SERUM_FROM_POTION =
        RECIPE_SERIALIZERS.register("serum_from_potion", () -> new SimpleCraftingRecipeSerializer<>(SerumFromPotionRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.never_albert.vampirismadditions.recipe.LegacySwordMigrationRecipe>> LEGACY_SWORD_MIGRATION =
        RECIPE_SERIALIZERS.register("legacy_sword_migration", () -> new SimpleCraftingRecipeSerializer<>(com.never_albert.vampirismadditions.recipe.LegacySwordMigrationRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.never_albert.vampirismadditions.recipe.FillBottleFromSyringeRecipe>> FILL_BOTTLE_FROM_SYRINGE =
        RECIPE_SERIALIZERS.register("fill_bottle_from_syringe", () -> new SimpleCraftingRecipeSerializer<>(com.never_albert.vampirismadditions.recipe.FillBottleFromSyringeRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.never_albert.vampirismadditions.recipe.RerollVampireBookRecipe>> REROLL_VAMPIRE_BOOK =
        RECIPE_SERIALIZERS.register("reroll_vampire_book", () -> new SimpleCraftingRecipeSerializer<>(com.never_albert.vampirismadditions.recipe.RerollVampireBookRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<InfuserRecipe>> INFUSER =
        RECIPE_SERIALIZERS.register("infuser", InfuserRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<InfuserRecipe>> INFUSER_TYPE =
        RECIPE_TYPES.register("infuser", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "infuser")));

    public static void register(IEventBus modEventBus) {
        RECIPE_SERIALIZERS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
    }
}
