package com.never_albert.vampirismadditions;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(VampirismAdditions.MOD_ID)
public class VampirismAdditions {
    public static final String MOD_ID = "vampirism_additions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VampirismAdditions(IEventBus modEventBus) {
        LOGGER.info("Initializing {} (NeoForge 1.21.1)", MOD_ID);
    }
}
