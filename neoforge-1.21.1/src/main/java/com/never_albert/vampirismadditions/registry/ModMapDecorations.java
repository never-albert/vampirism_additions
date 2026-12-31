package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom explorer map decoration icons (Crypt & Ancient Remains)
 * and the custom crossbow vampire kill stat used by precision_1..3 tasks (NeoForge 1.21.1).
 */
public class ModMapDecorations {
    public static final DeferredRegister<MapDecorationType> MAP_DECORATION_TYPES =
        DeferredRegister.create(Registries.MAP_DECORATION_TYPE, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<ResourceLocation> CUSTOM_STATS =
        DeferredRegister.create(Registries.CUSTOM_STAT, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<MapDecorationType, MapDecorationType> ANCIENT_REMAINS =
        MAP_DECORATION_TYPES.register("ancient_remains", () -> new MapDecorationType(
            ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "ancient_remains"),
            true, 0x851609, false, true
        ));

    public static final DeferredHolder<MapDecorationType, MapDecorationType> CRYPT =
        MAP_DECORATION_TYPES.register("crypt", () -> new MapDecorationType(
            ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "crypt"),
            true, 0x671787, false, true
        ));

    public static final ResourceLocation VAMPIRE_KILLED_WITH_CROSSBOW_ID =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire_killed_with_crossbow");

    public static final DeferredHolder<ResourceLocation, ResourceLocation> VAMPIRE_KILLED_WITH_CROSSBOW =
        CUSTOM_STATS.register("vampire_killed_with_crossbow", () -> VAMPIRE_KILLED_WITH_CROSSBOW_ID);

    public static void register(IEventBus modEventBus) {
        MAP_DECORATION_TYPES.register(modEventBus);
        CUSTOM_STATS.register(modEventBus);
    }

    public static void registerStatFormatters() {
        Stats.CUSTOM.get(VAMPIRE_KILLED_WITH_CROSSBOW_ID, StatFormatter.DEFAULT);
    }
}
