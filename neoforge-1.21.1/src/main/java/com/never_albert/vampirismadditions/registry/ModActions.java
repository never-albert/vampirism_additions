package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.action.ChangeWeatherAction;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModActions {
    public static final DeferredRegister<IAction<?>> ACTIONS =
        DeferredRegister.create(VampirismRegistries.Keys.ACTION, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<IAction<?>, IAction<IVampirePlayer>> CHANGE_WEATHER =
        ACTIONS.register("change_weather", ChangeWeatherAction::new);

    public static void register(IEventBus modEventBus) {
        ACTIONS.register(modEventBus);
    }
}
