package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.action.ChangeWeatherAction;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModActions {
    public static final DeferredRegister<IAction<?>> ACTIONS =
        DeferredRegister.create(VampirismRegistries.ACTIONS_ID, VampirismAdditions.MOD_ID);

    public static final RegistryObject<IAction<IVampirePlayer>> CHANGE_WEATHER =
        ACTIONS.register("change_weather", ChangeWeatherAction::new);

    public static void register(IEventBus modEventBus) {
        ACTIONS.register(modEventBus);
    }
}
