package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.skills.ActionSkill;
import de.teamlapen.vampirism.entity.player.skills.VampirismSkill;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModSkills {
    public static final DeferredRegister<ISkill<?>> SKILLS =
        DeferredRegister.create(VampirismRegistries.SKILLS_ID, VampirismAdditions.MOD_ID);

    public static final RegistryObject<ISkill<IVampirePlayer>> BAT_WINGS = SKILLS.register("bat_wings",
        () -> new VampirismSkill.SimpleVampireSkill(2, true)
            .setHasDefaultDescription()
            .setToggleActions(
                player -> BatWingsProvider.get(player.getRepresentingPlayer()).ifPresent(data -> data.setWingsEnabled(true)),
                player -> BatWingsProvider.get(player.getRepresentingPlayer()).ifPresent(data -> {
                    data.setWingsEnabled(false);
                    data.closeWings(player.getRepresentingPlayer(), true);
                })
            )
    );

    public static final RegistryObject<ISkill<IVampirePlayer>> CHANGE_WEATHER = SKILLS.register("change_weather",
        () -> new ActionSkill<>(ModActions.CHANGE_WEATHER, 2, true)
            .setHasDefaultDescription()
    );

    public static void register(IEventBus modEventBus) {
        SKILLS.register(modEventBus);
    }
}
