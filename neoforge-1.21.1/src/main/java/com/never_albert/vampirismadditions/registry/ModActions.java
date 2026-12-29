package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.action.AuraOfDarknessAction;
import com.never_albert.vampirismadditions.action.ChangeWeatherAction;
import com.never_albert.vampirismadditions.action.InquisitorAction;
import com.never_albert.vampirismadditions.action.MistAction;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModActions {
    public static final DeferredRegister<IAction<?>> ACTIONS =
        DeferredRegister.create(VampirismRegistries.Keys.ACTION, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<IAction<?>, IAction<IVampirePlayer>> CHANGE_WEATHER =
        ACTIONS.register("change_weather", ChangeWeatherAction::new);

    public static final DeferredHolder<IAction<?>, IAction<IVampirePlayer>> MIST =
        ACTIONS.register("mist", MistAction::new);

    public static final DeferredHolder<IAction<?>, IAction<IVampirePlayer>> AURA_OF_DARKNESS =
        ACTIONS.register("aura_of_darkness", AuraOfDarknessAction::new);

    public static final DeferredHolder<IAction<?>, IAction<IHunterPlayer>> INQUISITOR =
        ACTIONS.register("inquisitor", InquisitorAction::new);

    public static void register(IEventBus modEventBus) {
        ACTIONS.register(modEventBus);
    }
}
