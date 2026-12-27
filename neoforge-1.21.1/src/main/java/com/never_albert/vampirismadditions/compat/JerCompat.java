package com.never_albert.vampirismadditions.compat;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.core.ModEntities;
import de.teamlapen.vampirism.entity.converted.ConvertedVillagerEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Optional Just Enough Resources (JER) integration via reflection (no hard dependency).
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
            Constructor<?> dropCtor = lootDropClass.getConstructor(ItemStack.class, float.class);
            Class<?> dropArrayClass = Array.newInstance(lootDropClass, 0).getClass();
            Method registerMethod = mobRegistry.getClass().getMethod("register", LivingEntity.class, dropArrayClass);

            // Converted Villager -> Weak Vampire Fang (35%)
            ConvertedVillagerEntity convertedVillager = ModEntities.VILLAGER_CONVERTED.get().create(level);
            if (convertedVillager != null) {
                convertedVillager.setCustomName(ModEntities.VILLAGER_CONVERTED.get().getDescription());
                convertedVillager.getEntityData().set(convertedVillager.getSourceEntityDataParam(), "minecraft:villager");
                Object drop = dropCtor.newInstance(new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get()), 0.35F);
                Object arr = Array.newInstance(lootDropClass, 1);
                Array.set(arr, 0, drop);
                registerMethod.invoke(mobRegistry, convertedVillager, arr);
            }

            // Vampire Baron (Level 6) -> Pure Blood (6/5) (100%)
            LivingEntity baron = ModEntities.VAMPIRE_BARON.get().create(level);
            if (baron != null) {
                Object drop = dropCtor.newInstance(new ItemStack(ModItems.PURE_BLOOD_5.get()), 1.0F);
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
