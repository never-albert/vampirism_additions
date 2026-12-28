package com.never_albert.vampirismadditions.registry;

import com.mojang.serialization.MapCodec;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.KingData;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.task.ITaskRewardInstance;
import de.teamlapen.vampirism.api.entity.player.task.TaskReward;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.critereon.EntitySubPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Registers the King/Queen entity sub-predicate (for unlocking the King skill tree tab)
 * and the King task reward (granted by the Vampire Representative's big quest).
 */
public class ModKingContent {
    public static final DeferredRegister<MapCodec<? extends EntitySubPredicate>> ENTITY_SUB_PREDICATES =
        DeferredRegister.create(Registries.ENTITY_SUB_PREDICATE_TYPE, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<MapCodec<? extends TaskReward>> TASK_REWARDS =
        DeferredRegister.create(VampirismRegistries.Keys.TASK_REWARD, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<MapCodec<? extends ITaskRewardInstance>> TASK_REWARD_INSTANCES =
        DeferredRegister.create(VampirismRegistries.Keys.TASK_REWARD_INSTANCE, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<de.teamlapen.vampirism.api.items.oil.IOil> OILS =
        DeferredRegister.create(VampirismRegistries.Keys.OIL, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<de.teamlapen.vampirism.api.items.oil.IOil, de.teamlapen.vampirism.items.oil.Oil> SOVEREIGN_BLOOD_OIL =
        OILS.register("sovereign_blood", () -> new de.teamlapen.vampirism.items.oil.Oil(0xff1785));

    public static final DeferredHolder<de.teamlapen.vampirism.api.items.oil.IOil, com.never_albert.vampirismadditions.item.SpecialWeaponOil> BLEEDING_OIL =
        OILS.register("bleeding", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xAA0000, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.BLEEDING));

    public static final DeferredHolder<de.teamlapen.vampirism.api.items.oil.IOil, com.never_albert.vampirismadditions.item.SpecialWeaponOil> GARLIC_OIL =
        OILS.register("garlic", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xFFFFFF, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.GARLIC));

    public static final DeferredHolder<de.teamlapen.vampirism.api.items.oil.IOil, com.never_albert.vampirismadditions.item.SpecialWeaponOil> SPITFIRE_OIL =
        OILS.register("spitfire", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xFF2211, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.SPITFIRE));

    public static final DeferredHolder<de.teamlapen.vampirism.api.items.oil.IOil, com.never_albert.vampirismadditions.item.SpecialWeaponOil> VAMPIRE_KILLER_OIL =
        OILS.register("vampire_killer", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0x7A0073, 15, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.VAMPIRE_KILLER));

    public static final DeferredHolder<MapCodec<? extends EntitySubPredicate>, MapCodec<IsKingPredicate>> IS_KING_PREDICATE =
        ENTITY_SUB_PREDICATES.register("is_king", () -> IsKingPredicate.CODEC);

    public static final DeferredHolder<MapCodec<? extends EntitySubPredicate>, MapCodec<IsMarshallPredicate>> IS_MARSHALL_PREDICATE =
        ENTITY_SUB_PREDICATES.register("is_marshall", () -> IsMarshallPredicate.CODEC);

    public static final DeferredHolder<MapCodec<? extends TaskReward>, MapCodec<KingTaskReward>> KING_REWARD =
        TASK_REWARDS.register("king_reward", () -> KingTaskReward.CODEC);

    public static final DeferredHolder<MapCodec<? extends ITaskRewardInstance>, MapCodec<KingTaskRewardInstance>> KING_REWARD_INSTANCE =
        TASK_REWARD_INSTANCES.register("king_reward", () -> KingTaskRewardInstance.CODEC);

    public static void register(IEventBus modEventBus) {
        ENTITY_SUB_PREDICATES.register(modEventBus);
        TASK_REWARDS.register(modEventBus);
        TASK_REWARD_INSTANCES.register(modEventBus);
        OILS.register(modEventBus);
    }

    public static final class IsKingPredicate implements EntitySubPredicate {
        public static final IsKingPredicate INSTANCE = new IsKingPredicate();
        public static final MapCodec<IsKingPredicate> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public @NotNull MapCodec<? extends EntitySubPredicate> codec() {
            return CODEC;
        }

        @Override
        public boolean matches(@NotNull Entity entity, @NotNull ServerLevel level, @Nullable Vec3 pos) {
            return entity instanceof Player player && ModAttachments.getKingData(player).isKing();
        }
    }

    public static final class IsMarshallPredicate implements EntitySubPredicate {
        public static final IsMarshallPredicate INSTANCE = new IsMarshallPredicate();
        public static final MapCodec<IsMarshallPredicate> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public @NotNull MapCodec<? extends EntitySubPredicate> codec() {
            return CODEC;
        }

        @Override
        public boolean matches(@NotNull Entity entity, @NotNull ServerLevel level, @Nullable Vec3 pos) {
            return entity instanceof Player player && ModAttachments.getKingData(player).isMarshall();
        }
    }

    public static final class KingTaskReward implements TaskReward {
        public static final KingTaskReward INSTANCE = new KingTaskReward();
        public static final MapCodec<KingTaskReward> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public @NotNull ITaskRewardInstance createInstance(@NotNull IFactionPlayer<?> player) {
            return KingTaskRewardInstance.INSTANCE;
        }

        @Override
        public @NotNull MapCodec<? extends TaskReward> codec() {
            return CODEC;
        }

        @Override
        public @NotNull Component description() {
            return Component.translatable("task_reward.vampirism_additions.king_reward");
        }
    }

    public static final class KingTaskRewardInstance implements ITaskRewardInstance {
        public static final KingTaskRewardInstance INSTANCE = new KingTaskRewardInstance();
        public static final MapCodec<KingTaskRewardInstance> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public void applyReward(@NotNull IFactionPlayer<?> factionPlayer) {
            if (!(factionPlayer.getRepresentingPlayer() instanceof ServerPlayer player)) return;
            KingData.becomeKing(player);
            boolean female = FactionPlayerHandler.getOpt(player)
                .map(h -> h.titleGender() == IPlayableFaction.TitleGender.FEMALE)
                .orElse(false);
            String key = female ? "message.vampirism_additions.become_queen" : "message.vampirism_additions.become_king";
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        @Override
        public @NotNull MapCodec<? extends ITaskRewardInstance> codec() {
            return CODEC;
        }
    }
}
