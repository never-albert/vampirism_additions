package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.skill.IKingSkill;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.ISkillTree;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.entity.player.skills.ActionSkill;
import de.teamlapen.vampirism.entity.player.skills.VampirismSkill;
import de.teamlapen.vampirism.entity.player.vampire.skills.VampireSkills;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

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

    public static final ResourceKey<ISkillTree> KING_TREE =
        ResourceKey.create(VampirismRegistries.Keys.SKILL_TREE,
            ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire/king"));

    public static final ResourceKey<ISkillTree> MARSHALL_TREE =
        ResourceKey.create(VampirismRegistries.Keys.SKILL_TREE,
            ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "hunter/marshall"));

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> CHANGE_WEATHER = SKILLS.register("change_weather",
        () -> new ActionSkill<>(ModActions.CHANGE_WEATHER, VampireSkills.Trees.LEVEL, 2, true)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> KING_ROOT = SKILLS.register("king_root",
        () -> new KingRootSkill(0)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> MIST = SKILLS.register("mist",
        () -> new KingActionSkill(ModActions.MIST, KING_TREE, 1)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<IVampirePlayer>> AURA_OF_DARKNESS = SKILLS.register("aura_of_darkness",
        () -> new KingActionSkill(ModActions.AURA_OF_DARKNESS, KING_TREE, 1)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> MARSHALL_ROOT = SKILLS.register("marshall_root",
        () -> new MarshallSkill(0, false)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> MASTER_ALCHEMIST = SKILLS.register("master_alchemist",
        () -> new MarshallSkill(1, true)
            .setHasDefaultDescription()
    );

    public static final DeferredHolder<ISkill<?>, ISkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer>> ULTIMATE_BREWER = SKILLS.register("ultimate_brewer",
        () -> new MarshallSkill(1, true)
            .setHasDefaultDescription()
    );

    private static class MarshallSkill extends VampirismSkill<de.teamlapen.vampirism.api.entity.player.hunter.IHunterPlayer> implements IKingSkill {
        private final boolean requiresPoint;

        MarshallSkill(int skillPointCost, boolean requiresPoint) {
            super(com.mojang.datafixers.util.Either.left(MARSHALL_TREE), skillPointCost, true);
            this.requiresPoint = requiresPoint;
        }

        @Override
        public boolean requiresRoyalPoint() {
            return this.requiresPoint;
        }

        @Override
        public java.util.Optional<de.teamlapen.vampirism.api.entity.factions.IPlayableFaction<?>> getFaction() {
            return java.util.Optional.of(de.teamlapen.vampirism.api.VReference.HUNTER_FACTION);
        }
    }

    private static class KingRootSkill extends VampirismSkill<IVampirePlayer> implements IKingSkill {
        KingRootSkill(int skillPointCost) {
            super(com.mojang.datafixers.util.Either.left(KING_TREE), skillPointCost, true);
        }

        @Override
        public boolean requiresRoyalPoint() {
            return false;
        }

        @Override
        public java.util.Optional<de.teamlapen.vampirism.api.entity.factions.IPlayableFaction<?>> getFaction() {
            return java.util.Optional.of(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION);
        }
    }

    private static class KingActionSkill extends ActionSkill<IVampirePlayer> implements IKingSkill {
        KingActionSkill(Supplier<? extends IAction<IVampirePlayer>> action, ResourceKey<ISkillTree> tree, int cost) {
            super(action, tree, cost, true);
        }
    }

    public static void register(IEventBus modEventBus) {
        SKILLS.register(modEventBus);
    }
}
