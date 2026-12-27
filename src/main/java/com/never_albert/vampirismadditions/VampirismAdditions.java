package com.never_albert.vampirismadditions;

import com.mojang.logging.LogUtils;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModActions;
import com.never_albert.vampirismadditions.registry.ModBlockEntities;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import com.never_albert.vampirismadditions.registry.ModFluids;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModSkills;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(VampirismAdditions.MOD_ID)
public class VampirismAdditions {
    public static final String MOD_ID = "vampirism_additions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VampirismAdditions(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ModFluids.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModActions.register(modEventBus);
        ModSkills.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        LOGGER.info("Initializing {}", MOD_ID);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
