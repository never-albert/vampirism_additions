package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.network.ModNetwork;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.skills.ActionSkill;
import de.teamlapen.vampirism.entity.player.skills.VampirismSkill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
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
                player -> {
                    Player p = player.getRepresentingPlayer();
                    BatWingsProvider.get(p).ifPresent(data -> data.setWingsEnabled(true));
                    if (p instanceof ServerPlayer serverPlayer) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                },
                player -> {
                    Player p = player.getRepresentingPlayer();
                    BatWingsProvider.get(p).ifPresent(data -> {
                        data.setWingsEnabled(false);
                        data.closeWings(p, true);
                    });
                    if (p instanceof ServerPlayer serverPlayer) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                }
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
