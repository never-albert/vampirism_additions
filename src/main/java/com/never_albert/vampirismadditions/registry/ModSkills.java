package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.skill.IKingSkill;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.skills.ActionSkill;
import de.teamlapen.vampirism.entity.player.skills.VampirismSkill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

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

    public static final RegistryObject<ISkill<IVampirePlayer>> KING_ROOT = SKILLS.register("king_root",
        () -> new KingRootSkill(0)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<IVampirePlayer>> MIST = SKILLS.register("mist",
        () -> new KingActionSkill(ModActions.MIST, 1)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<IVampirePlayer>> AURA_OF_DARKNESS = SKILLS.register("aura_of_darkness",
        () -> new KingActionSkill(ModActions.AURA_OF_DARKNESS, 1)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> MARSHALL_ROOT = SKILLS.register("marshall_root",
        () -> new MarshallSkill(0, false)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> MASTER_ALCHEMIST = SKILLS.register("master_alchemist",
        () -> new MarshallSkill(1, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> ULTIMATE_BREWER = SKILLS.register("ultimate_brewer",
        () -> new MarshallSkill(1, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> CRUCIFIX_REPELLING = SKILLS.register("crucifix_repelling",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> NEAR_BREACH_REFORGING = SKILLS.register("near_breach_reforging",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> INQUISITOR = SKILLS.register("inquisitor",
        () -> new ActionSkill<>(ModActions.INQUISITOR, 2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> DUAL_WIELDING = SKILLS.register("dual_wielding",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> HOW_TO_ACTUALLY_USE_AXE = SKILLS.register("how_to_actually_use_axe",
        () -> new VampirismSkill.SimpleHunterSkill(3, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> HOW_TO_ACTUALLY_USE_STAKE = SKILLS.register("how_to_actually_use_stake",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> ARMOR_BOUND_SWIFTNESS = SKILLS.register("armor_bound_swiftness",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    public static final RegistryObject<ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> ARMOR_BOUND_HIGHVAULT = SKILLS.register("armor_bound_highvault",
        () -> new VampirismSkill.SimpleHunterSkill(2, true)
            .setHasDefaultDescription()
    );

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static final RegistryObject<ISkill<?>> WEREWOLF_RAM =
        net.minecraftforge.fml.ModList.get().isLoaded("werewolves")
            ? SKILLS.register("werewolf_ram",
                () -> new WerewolfPassiveSkill(2).setHasDefaultDescription())
            : null;

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static class WerewolfPassiveSkill extends VampirismSkill {
        WerewolfPassiveSkill(int cost) {
            super(cost, true);
        }

        @Override
        public java.util.Optional<de.teamlapen.vampirism.api.entity.factions.IPlayableFaction<?>> getFaction() {
            var f = de.teamlapen.vampirism.api.VampirismAPI.factionRegistry()
                .getFactionByID(new net.minecraft.resources.ResourceLocation("werewolves", "werewolf"));
            if (f instanceof de.teamlapen.vampirism.api.entity.factions.IPlayableFaction<?> pf) {
                return java.util.Optional.of(pf);
            }
            return java.util.Optional.empty();
        }
    }

    private static class MarshallSkill extends VampirismSkill.SimpleHunterSkill implements IKingSkill {
        private final boolean requiresPoint;

        MarshallSkill(int cost, boolean requiresPoint) {
            super(cost, true);
            this.requiresPoint = requiresPoint;
        }

        @Override
        public boolean requiresRoyalPoint() {
            return this.requiresPoint;
        }
    }

    private static class KingRootSkill extends VampirismSkill.SimpleVampireSkill implements IKingSkill {
        KingRootSkill(int cost) {
            super(cost, true);
        }

        @Override
        public boolean requiresRoyalPoint() {
            return false;
        }
    }

    private static class KingActionSkill extends ActionSkill<IVampirePlayer> implements IKingSkill {
        KingActionSkill(Supplier<? extends IAction<IVampirePlayer>> action, int cost) {
            super(action, cost, true);
        }
    }

    public static void register(IEventBus modEventBus) {
        SKILLS.register(modEventBus);
    }
}
