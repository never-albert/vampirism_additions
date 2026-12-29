package com.never_albert.vampirismadditions.registry;

import com.mojang.serialization.Codec;
import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.KingData;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.task.ITaskRewardInstance;
import de.teamlapen.vampirism.api.entity.player.task.TaskReward;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;

/**
 * Registers the King/Queen task reward (Forge 1.20.1).
 */
public class ModKingContent {
    public static final DeferredRegister<Codec<? extends TaskReward>> TASK_REWARDS =
        DeferredRegister.create(VampirismRegistries.TASK_REWARD_ID, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<Codec<? extends ITaskRewardInstance>> TASK_REWARD_INSTANCES =
        DeferredRegister.create(VampirismRegistries.TASK_REWARD_INSTANCE_ID, VampirismAdditions.MOD_ID);

    public static final DeferredRegister<de.teamlapen.vampirism.api.items.oil.IOil> OILS =
        DeferredRegister.create(VampirismRegistries.OILS_ID, VampirismAdditions.MOD_ID);

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SOVEREIGN_BLOOD_OIL =
        OILS.register("sovereign_blood", () -> new de.teamlapen.vampirism.items.oil.Oil(0xff1785));

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> BLEEDING_OIL =
        OILS.register("bleeding", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xAA0000, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.BLEEDING));

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> GARLIC_OIL =
        OILS.register("garlic", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xFFFFFF, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.GARLIC));

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SPITFIRE_OIL =
        OILS.register("spitfire", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0xFF2211, 20, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.SPITFIRE));

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> VAMPIRE_KILLER_OIL =
        OILS.register("vampire_killer", () -> new com.never_albert.vampirismadditions.item.SpecialWeaponOil(0x7A0073, 15, com.never_albert.vampirismadditions.item.SpecialWeaponOil.Kind.VAMPIRE_KILLER));

    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> POISON_STRONG_OIL =
        OILS.register("poison_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.POISON, 50, 15, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> WEAKNESS_STRONG_OIL =
        OILS.register("weakness_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.WEAKNESS, 50, 15, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SLOWNESS_STRONG_OIL =
        OILS.register("slowness_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 15, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> HEALING_STRONG_OIL =
        OILS.register("healing_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.HEAL, 1, 5, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> FIRE_RESISTANCE_STRONG_OIL =
        OILS.register("fire_resistance_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400, 20, 0));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SWIFTNESS_STRONG_OIL =
        OILS.register("swiftness_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 200, 15, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> REGENERATION_STRONG_OIL =
        OILS.register("regeneration_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.REGENERATION, 100, 10, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> NIGHT_VISION_STRONG_OIL =
        OILS.register("night_vision_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 200, 15, 0));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> STRENGTH_STRONG_OIL =
        OILS.register("strength_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 100, 10, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> JUMP_STRONG_OIL =
        OILS.register("jump_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.JUMP, 100, 20, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> WATER_BREATHING_STRONG_OIL =
        OILS.register("water_breathing_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 400, 15, 0));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> INVISIBILITY_STRONG_OIL =
        OILS.register("invisibility_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.INVISIBILITY, 200, 15, 0));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SLOW_FALLING_STRONG_OIL =
        OILS.register("slow_falling_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 400, 20, 0));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> LUCK_STRONG_OIL =
        OILS.register("luck_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.LUCK, 200, 20, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> HARM_STRONG_OIL =
        OILS.register("harm_strong", () -> new com.never_albert.vampirismadditions.item.StrongEffectWeaponOil(net.minecraft.world.effect.MobEffects.HARM, 1, 5, 1));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> SMELT_STRONG_OIL =
        OILS.register("smelt_strong", () -> new de.teamlapen.vampirism.items.oil.SmeltingOil(0x123456, 60));
    public static final RegistryObject<de.teamlapen.vampirism.api.items.oil.IOil> EVASION_STRONG_OIL =
        OILS.register("evasion_strong", () -> new de.teamlapen.vampirism.items.oil.EvasionOil(0x888800, 60) {
            @Override
            public float evasionChance() {
                return super.evasionChance() * 2.0F;
            }
        });

    public static final RegistryObject<Codec<? extends TaskReward>> KING_REWARD =
        TASK_REWARDS.register("king_reward", () -> KingTaskReward.CODEC);

    public static final RegistryObject<Codec<? extends ITaskRewardInstance>> KING_REWARD_INSTANCE =
        TASK_REWARD_INSTANCES.register("king_reward", () -> KingTaskRewardInstance.CODEC);

    public static void register(IEventBus modEventBus) {
        TASK_REWARDS.register(modEventBus);
        TASK_REWARD_INSTANCES.register(modEventBus);
        OILS.register(modEventBus);
    }

    public static final class KingTaskReward implements TaskReward {
        public static final KingTaskReward INSTANCE = new KingTaskReward();
        public static final Codec<KingTaskReward> CODEC = Codec.unit(INSTANCE);

        @Override
        public @NotNull ITaskRewardInstance createInstance(@NotNull IFactionPlayer<?> player) {
            return KingTaskRewardInstance.INSTANCE;
        }

        @Override
        public @NotNull Codec<? extends TaskReward> codec() {
            return CODEC;
        }

        @Override
        public @NotNull Component description() {
            return Component.translatable("task_reward.vampirism_additions.king_reward");
        }
    }

    public static final class KingTaskRewardInstance implements ITaskRewardInstance {
        public static final KingTaskRewardInstance INSTANCE = new KingTaskRewardInstance();
        public static final Codec<KingTaskRewardInstance> CODEC = Codec.unit(INSTANCE);

        @Override
        public void applyReward(@NotNull IFactionPlayer<?> factionPlayer) {
            if (!(factionPlayer.getRepresentingPlayer() instanceof ServerPlayer player)) return;
            KingData.becomeKing(player);
            boolean female = FactionPlayerHandler.getOpt(player)
                .map(FactionPlayerHandler::useFemaleLordTitle)
                .orElse(false);
            String key = female ? "message.vampirism_additions.become_queen" : "message.vampirism_additions.become_king";
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        @Override
        public @NotNull Codec<? extends ITaskRewardInstance> codec() {
            return CODEC;
        }
    }
}
