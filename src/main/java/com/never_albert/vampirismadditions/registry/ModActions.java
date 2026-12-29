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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModActions {
    public static final DeferredRegister<IAction<?>> ACTIONS =
        DeferredRegister.create(VampirismRegistries.ACTIONS_ID, VampirismAdditions.MOD_ID);

    public static final RegistryObject<IAction<IVampirePlayer>> CHANGE_WEATHER =
        ACTIONS.register("change_weather", ChangeWeatherAction::new);

    public static final RegistryObject<IAction<IVampirePlayer>> MIST =
        ACTIONS.register("mist", MistAction::new);

    public static final RegistryObject<IAction<IVampirePlayer>> AURA_OF_DARKNESS =
        ACTIONS.register("aura_of_darkness", AuraOfDarknessAction::new);

    public static final RegistryObject<IAction<IHunterPlayer>> INQUISITOR =
        ACTIONS.register("inquisitor", InquisitorAction::new);

    public static void register(IEventBus modEventBus) {
        ACTIONS.register(modEventBus);
    }
}
