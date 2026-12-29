package com.never_albert.vampirismadditions.compat;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.core.ModEntities;
import de.teamlapen.vampirism.entity.converted.ConvertedVillagerEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Optional Just Enough Resources (JER) integration via reflection (no hard dependency).
 * Registers Dracula (only Sovereign Blood 15-48), Ghost, Converted Villager, and Level 6 Baron drops.
 */
public final class JerCompat {
    private static boolean registered = false;

    private JerCompat() {}

    public static void register() {
        if (registered || !ModList.get().isLoaded("jeresources")) return;
        try {
            Class<?> jerApiClass = Class.forName("jeresources.compatibility.api.JERAPI");
            Object api = jerApiClass.getMethod("getInstance").invoke(null);
            if (api == null) return;

            Level level = (Level) api.getClass().getMethod("getLevel").invoke(api);
            Object mobRegistry = api.getClass().getMethod("getMobRegistry").invoke(api);
            if (level == null || mobRegistry == null) return;

            Class<?> lootDropClass = Class.forName("jeresources.api.drop.LootDrop");
            Class<?> conditionalClass = Class.forName("jeresources.api.conditionals.Conditional");
            Class<?> conditionalArrayClass = Array.newInstance(conditionalClass, 0).getClass();
            Constructor<?> chanceDropCtor = lootDropClass.getConstructor(ItemStack.class, float.class);
            Constructor<?> rangeDropCtor = lootDropClass.getConstructor(ItemStack.class, int.class, int.class, float.class, conditionalArrayClass);
            Object emptyConds = Array.newInstance(conditionalClass, 0);

            Class<?> dropArrayClass = Array.newInstance(lootDropClass, 0).getClass();
            Method registerMethod = mobRegistry.getClass().getMethod("register", LivingEntity.class, dropArrayClass);

            // Dracula -> ONLY Sovereign Blood (15-48, 100%)
            LivingEntity dracula = com.never_albert.vampirismadditions.registry.ModEntities.DRACULA.get().create(level);
            if (dracula != null) {
                Object drop = rangeDropCtor.newInstance(new ItemStack(ModItems.SOVEREIGN_BLOOD.get()), 15, 48, 1.0F, emptyConds);
                Object arr = Array.newInstance(lootDropClass, 1);
                Array.set(arr, 0, drop);
                registerMethod.invoke(mobRegistry, dracula, arr);
            }

            // Ghost -> Vampire Soul Orb (45%) + Glowstone Dust (0-2)
            LivingEntity ghost = com.never_albert.vampirismadditions.registry.ModEntities.GHOST.get().create(level);
            if (ghost != null) {
                Object orbDrop = chanceDropCtor.newInstance(new ItemStack(de.teamlapen.vampirism.core.ModItems.SOUL_ORB_VAMPIRE.get()), 0.45F);
                Object dustDrop = rangeDropCtor.newInstance(new ItemStack(Items.GLOWSTONE_DUST), 0, 2, 1.0F, emptyConds);
                Object arr = Array.newInstance(lootDropClass, 2);
                Array.set(arr, 0, orbDrop);
                Array.set(arr, 1, dustDrop);
                registerMethod.invoke(mobRegistry, ghost, arr);
            }

            // Converted Villager -> Weak Vampire Fang (35%)
            ConvertedVillagerEntity convertedVillager = ModEntities.VILLAGER_CONVERTED.get().create(level);
            if (convertedVillager != null) {
                convertedVillager.setCustomName(ModEntities.VILLAGER_CONVERTED.get().getDescription());
                convertedVillager.getEntityData().set(convertedVillager.getSourceEntityDataParam(), "minecraft:villager");
                Object drop = chanceDropCtor.newInstance(new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get()), 0.35F);
                Object arr = Array.newInstance(lootDropClass, 1);
                Array.set(arr, 0, drop);
                registerMethod.invoke(mobRegistry, convertedVillager, arr);
            }

            // Vampire Baron (Level 6) -> Pure Blood (6/5) (100%)
            LivingEntity baron = ModEntities.VAMPIRE_BARON.get().create(level);
            if (baron != null) {
                Object drop = chanceDropCtor.newInstance(new ItemStack(ModItems.PURE_BLOOD_5.get()), 1.0F);
                Object arr = Array.newInstance(lootDropClass, 1);
                Array.set(arr, 0, drop);
                registerMethod.invoke(mobRegistry, baron, arr);
            }

            registered = true;
            VampirismAdditions.LOGGER.info("Registered Just Enough Resources (JER) mob drop entries for {}", VampirismAdditions.MOD_ID);
        } catch (Throwable t) {
            VampirismAdditions.LOGGER.warn("Could not register JER integration: {}", t.getMessage());
        }
    }
}
