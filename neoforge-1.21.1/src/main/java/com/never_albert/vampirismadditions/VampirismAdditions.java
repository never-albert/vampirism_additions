package com.never_albert.vampirismadditions;

import com.mojang.logging.LogUtils;
import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModFluids;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModSkills;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(VampirismAdditions.MOD_ID)
public class VampirismAdditions {
    public static final String MOD_ID = "vampirism_additions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VampirismAdditions(IEventBus modEventBus) {
        ModAttachments.register(modEventBus);
        ModFluids.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModActions.register(modEventBus);
        ModSkills.register(modEventBus);
        LOGGER.info("Initializing {} (NeoForge 1.21.1)", MOD_ID);
    }
}
