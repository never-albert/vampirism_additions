package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registers custom crossbow vampire kill stat used by precision_1..3 tasks (Forge 1.20.1).
 */
public class ModMapDecorations {
    public static final DeferredRegister<ResourceLocation> CUSTOM_STATS =
        DeferredRegister.create(Registries.CUSTOM_STAT, VampirismAdditions.MOD_ID);

    public static final ResourceLocation VAMPIRE_KILLED_WITH_CROSSBOW_ID =
        new ResourceLocation(VampirismAdditions.MOD_ID, "vampire_killed_with_crossbow");

    public static final RegistryObject<ResourceLocation> VAMPIRE_KILLED_WITH_CROSSBOW =
        CUSTOM_STATS.register("vampire_killed_with_crossbow", () -> VAMPIRE_KILLED_WITH_CROSSBOW_ID);

    public static void register(IEventBus modEventBus) {
        CUSTOM_STATS.register(modEventBus);
    }

    public static void registerStatFormatters() {
        Stats.CUSTOM.get(VAMPIRE_KILLED_WITH_CROSSBOW_ID, StatFormatter.DEFAULT);
    }
}
