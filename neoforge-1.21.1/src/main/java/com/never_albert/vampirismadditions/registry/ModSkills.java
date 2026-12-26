package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.network.ModNetwork;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.skills.ActionSkill;
import de.teamlapen.vampirism.entity.player.skills.VampirismSkill;
import de.teamlapen.vampirism.entity.player.vampire.skills.VampireSkills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSkills {
    public static final DeferredRegister<ISkill<?>> SKILLS =
        DeferredRegister.create(VampirismRegistries.Keys.SKILL, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> BAT_WINGS = SKILLS.register("bat_wings",
        () -> new VampirismSkill.SimpleVampireSkill(2, true)
            .setHasDefaultDescription()
            .setToggleActions(
                player -> {
                    Player p = player.getRepresentingPlayer();
                    ModAttachments.getBatWings(p).setWingsEnabled(true);
                    if (p instanceof ServerPlayer serverPlayer) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                },
                player -> {
                    Player p = player.getRepresentingPlayer();
                    BatWingsData data = ModAttachments.getBatWings(p);
                    data.setWingsEnabled(false);
                    data.closeWings(p, true);
                    if (p instanceof ServerPlayer serverPlayer) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                }
            )
    );

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> CHANGE_WEATHER = SKILLS.register("change_weather",
        () -> new ActionSkill<>(ModActions.CHANGE_WEATHER, VampireSkills.Trees.LEVEL, 2, true)
            .setHasDefaultDescription()
    );

    public static void register(IEventBus modEventBus) {
        SKILLS.register(modEventBus);
    }
}
