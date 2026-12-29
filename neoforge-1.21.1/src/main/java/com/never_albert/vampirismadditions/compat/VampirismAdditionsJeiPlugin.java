package com.never_albert.vampirismadditions.compat;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModRecipes;
import de.teamlapen.vampirism.core.ModEntities;
import de.teamlapen.vampirism.entity.converted.ConvertedVillagerEntity;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * JEI + Just Enough Resources (JER) integration (NeoForge 1.21.1):
 * - Registers Blood Infuser JEI category, catalyst, and recipes
 * - Registers Dracula (ONLY Sovereign Blood 15-48), Ghost, Converted Villager, and Level 6 Baron drops in JER
 * - Hides the 5 replaced Vampirism cloaks and 6 legacy Heartseeker/Heartstriker swords from JEI
 */
@JeiPlugin
public final class VampirismAdditionsJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "jei_plugin");

    private static final String[] REMOVED_VAMPIRISM_ITEMS = {
        "vampire_cloak_black_blue",
        "vampire_cloak_black_red",
        "vampire_cloak_black_white",
        "vampire_cloak_red_black",
        "vampire_cloak_white_black",
        "heart_seeker_normal",
        "heart_seeker_enhanced",
        "heart_seeker_ultimate",
        "heart_striker_normal",
        "heart_striker_enhanced",
        "heart_striker_ultimate"
    };

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(@NotNull IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new InfuserJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(@NotNull IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BLOOD_INFUSER.get()), InfuserJeiCategory.RECIPE_TYPE);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        // 1. Register Blood Infuser recipes
        if (Minecraft.getInstance().level != null) {
            var recipes = Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModRecipes.INFUSER_TYPE.get());
            registration.addRecipes(InfuserJeiCategory.RECIPE_TYPE, recipes);
        }

        // 2. Register JER mob drop entries
        if (!ModList.get().isLoaded("jeresources")) return;
        try {
            Class<?> jeiConfigClass = Class.forName("jeresources.jei.JEIConfig");
            RecipeType mobType = (RecipeType) jeiConfigClass.getField("MOB_TYPE").get(null);

            Class<?> mobEntryClass = Class.forName("jeresources.entry.MobEntry");
            Class<?> lootDropClass = Class.forName("jeresources.api.drop.LootDrop");
            Class<?> conditionalClass = Class.forName("jeresources.api.conditionals.Conditional");
            Class<?> conditionalArrayClass = Array.newInstance(conditionalClass, 0).getClass();
            Constructor<?> chanceDropCtor = lootDropClass.getConstructor(ItemStack.class, float.class);
            Constructor<?> rangeDropCtor = lootDropClass.getConstructor(ItemStack.class, int.class, int.class, float.class, conditionalArrayClass);
            Object emptyConds = Array.newInstance(conditionalClass, 0);

            Class<?> dropArrayClass = Array.newInstance(lootDropClass, 0).getClass();
            Method createMethod = mobEntryClass.getMethod("create", Supplier.class, dropArrayClass);

            List<Object> entries = new ArrayList<>();

            // Dracula -> ONLY Sovereign Blood (15-48, 100%)
            Supplier<LivingEntity> draculaSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                return lvl != null ? com.never_albert.vampirismadditions.registry.ModEntities.DRACULA.get().create(lvl) : null;
            };
            Object draculaDropArr = Array.newInstance(lootDropClass, 1);
            Array.set(draculaDropArr, 0, rangeDropCtor.newInstance(new ItemStack(ModItems.SOVEREIGN_BLOOD.get()), 15, 48, 1.0F, emptyConds));
            entries.add(createMethod.invoke(null, draculaSupplier, draculaDropArr));

            // Ghost -> Vampire Soul Orb (45%) + Glowstone Dust (0-2)
            Supplier<LivingEntity> ghostSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                return lvl != null ? com.never_albert.vampirismadditions.registry.ModEntities.GHOST.get().create(lvl) : null;
            };
            Object ghostDropArr = Array.newInstance(lootDropClass, 2);
            Array.set(ghostDropArr, 0, chanceDropCtor.newInstance(new ItemStack(de.teamlapen.vampirism.core.ModItems.SOUL_ORB_VAMPIRE.get()), 0.45F));
            Array.set(ghostDropArr, 1, rangeDropCtor.newInstance(new ItemStack(Items.GLOWSTONE_DUST), 0, 2, 1.0F, emptyConds));
            entries.add(createMethod.invoke(null, ghostSupplier, ghostDropArr));

            // Converted Villager -> Weak Vampire Fang (35%)
            Supplier<LivingEntity> villagerSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                if (lvl == null) return null;
                ConvertedVillagerEntity entity = ModEntities.VILLAGER_CONVERTED.get().create(lvl);
                if (entity != null) {
                    entity.setCustomName(ModEntities.VILLAGER_CONVERTED.get().getDescription());
                    entity.getEntityData().set(entity.getSourceEntityDataParam(), "minecraft:villager");
                }
                return entity;
            };
            Object villagerDropArr = Array.newInstance(lootDropClass, 1);
            Array.set(villagerDropArr, 0, chanceDropCtor.newInstance(new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get()), 0.35F));
            entries.add(createMethod.invoke(null, villagerSupplier, villagerDropArr));

            // Vampire Baron (Level 6) -> Pure Blood (6/5) (100%)
            Supplier<LivingEntity> baronSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                return lvl != null ? ModEntities.VAMPIRE_BARON.get().create(lvl) : null;
            };
            Object baronDropArr = Array.newInstance(lootDropClass, 1);
            Array.set(baronDropArr, 0, chanceDropCtor.newInstance(new ItemStack(ModItems.PURE_BLOOD_5.get()), 1.0F));
            entries.add(createMethod.invoke(null, baronSupplier, baronDropArr));

            registration.addRecipes(mobType, entries);
            VampirismAdditions.LOGGER.info("Added {} JER mob drop entries via JEI plugin", entries.size());
        } catch (Throwable t) {
            VampirismAdditions.LOGGER.warn("Failed to register JER mob drops in JEI plugin: {}", t.getMessage());
        }
    }

    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime runtime) {
        List<ItemStack> toHide = new ArrayList<>();
        for (String name : REMOVED_VAMPIRISM_ITEMS) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("vampirism", name));
            if (item != Items.AIR) {
                toHide.add(new ItemStack(item));
            }
        }
        if (!toHide.isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, toHide);
        }
    }
}
