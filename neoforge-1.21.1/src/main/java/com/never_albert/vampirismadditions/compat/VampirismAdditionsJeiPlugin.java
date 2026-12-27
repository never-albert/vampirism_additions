package com.never_albert.vampirismadditions.compat;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.core.ModEntities;
import de.teamlapen.vampirism.entity.converted.ConvertedVillagerEntity;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeType;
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

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * JEI + Just Enough Resources (JER) integration:
 * - Registers Converted Villager (Weak Vampire Fang 35%) and Vampire Baron (Pure Blood 6/5 100%) drops in JER
 * - Hides the 5 replaced default Vampirism cloaks from JEI
 */
@JeiPlugin
public final class VampirismAdditionsJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "jei_plugin");

    private static final String[] REMOVED_CLOAKS = {
        "vampire_cloak_black_blue",
        "vampire_cloak_black_red",
        "vampire_cloak_black_white",
        "vampire_cloak_red_black",
        "vampire_cloak_white_black"
    };

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded("jeresources")) return;
        try {
            Class<?> jeiConfigClass = Class.forName("jeresources.jei.JEIConfig");
            RecipeType mobType = (RecipeType) jeiConfigClass.getField("MOB_TYPE").get(null);

            Class<?> mobEntryClass = Class.forName("jeresources.entry.MobEntry");
            Class<?> lootDropClass = Class.forName("jeresources.api.drop.LootDrop");
            Constructor<?> dropCtor = lootDropClass.getConstructor(ItemStack.class, float.class);
            Class<?> dropArrayClass = Array.newInstance(lootDropClass, 0).getClass();
            Method createMethod = mobEntryClass.getMethod("create", Supplier.class, dropArrayClass);

            List<Object> entries = new ArrayList<>();

            // Converted Villager -> Weak Vampire Fang (35%)
            Supplier<LivingEntity> villagerSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                if (lvl == null) return null;
                ConvertedVillagerEntity entity = ModEntities.VILLAGER_CONVERTED.get().create(lvl);
                if (entity != null) {
                    // ConvertedVillagerEntity overrides getTypeName() to vanilla "Villager",
                    // so set custom name from its EntityType ("Vampire Villager" / "Вампир-Житель")
                    entity.setCustomName(ModEntities.VILLAGER_CONVERTED.get().getDescription());
                    entity.getEntityData().set(entity.getSourceEntityDataParam(), "minecraft:villager");
                }
                return entity;
            };
            Object villagerDropArr = Array.newInstance(lootDropClass, 1);
            Array.set(villagerDropArr, 0, dropCtor.newInstance(new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get()), 0.35F));
            entries.add(createMethod.invoke(null, villagerSupplier, villagerDropArr));

            // Vampire Baron (Level 6) -> Pure Blood (6/5) (100%)
            Supplier<LivingEntity> baronSupplier = () -> {
                Level lvl = Minecraft.getInstance().level;
                return lvl != null ? ModEntities.VAMPIRE_BARON.get().create(lvl) : null;
            };
            Object baronDropArr = Array.newInstance(lootDropClass, 1);
            Array.set(baronDropArr, 0, dropCtor.newInstance(new ItemStack(ModItems.PURE_BLOOD_5.get()), 1.0F));
            entries.add(createMethod.invoke(null, baronSupplier, baronDropArr));

            registration.addRecipes(mobType, entries);
            VampirismAdditions.LOGGER.info("Added {} JER mob drop entries via JEI plugin", entries.size());
        } catch (Throwable t) {
            VampirismAdditions.LOGGER.warn("Failed to register JER mob drops in JEI plugin: {}", t.getMessage());
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> toHide = new ArrayList<>();
        for (String name : REMOVED_CLOAKS) {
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
