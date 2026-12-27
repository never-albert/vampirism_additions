package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.entity.converted.ConvertedVillagerEntity;
import de.teamlapen.vampirism.entity.vampire.VampireBaronEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class RetroFeaturesEvents {
    private static final ResourceLocation ELDER_ADVANCEMENT =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "elder");
    private static final String BARON_LEVEL_6_TAG = "VampirismAdditionsLevel6";

    /**
     * Upgrade Baron level 5 (entityLevel == 4) to Baron level 6 (entityLevel == 5)
     * by right-clicking with a Vampire Book.
     */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof VampireBaronEntity baron)) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(de.teamlapen.vampirism.core.ModItems.VAMPIRE_BOOK.get())) return;
        if (baron.getEntityLevel() != 4 || baron.getPersistentData().getBoolean(BARON_LEVEL_6_TAG)) return;

        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            baron.setEntityLevel(5);
            baron.getPersistentData().putBoolean(BARON_LEVEL_6_TAG, true);
            applyLevel6Bonus(baron);
            baron.setHealth(baron.getMaxHealth());
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    baron.getX(), baron.getY() + 1.0D, baron.getZ(), 30, 0.5D, 0.8D, 0.5D, 0.05D);
                serverLevel.playSound(null, baron.blockPosition(), SoundEvents.WITHER_SPAWN,
                    SoundSource.HOSTILE, 0.8F, 0.6F);
            }
            player.sendSystemMessage(
                Component.translatable("message.vampirism_additions.baron.upgraded")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof VampireBaronEntity baron)) return;
        if (baron.getEntityLevel() >= 5) return;
        if (!baron.getPersistentData().getBoolean(BARON_LEVEL_6_TAG)) return;
        baron.setEntityLevel(5);
        applyLevel6Bonus(baron);
    }

    private static void applyLevel6Bonus(VampireBaronEntity baron) {
        float healthRatio = baron.getMaxHealth() > 0.0F ? baron.getHealth() / baron.getMaxHealth() : 1.0F;
        AttributeInstance maxHp = baron.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(Math.max(maxHp.getBaseValue() * 1.4D, 160.0D));
            baron.setHealth(baron.getMaxHealth() * healthRatio);
        }
        AttributeInstance dmg = baron.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() + 4.0D);
        }
    }

    /**
     * Drops:
     * - Weak Vampire Fang from Converted Villagers only (35% chance)
     * - Pure Blood 6 from Baron level 6 (100% chance)
     */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        if (entity instanceof ConvertedVillagerEntity && entity.getRandom().nextFloat() < 0.35F) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get())));
        } else if (entity instanceof VampireBaronEntity baron && baron.getEntityLevel() >= 5) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.PURE_BLOOD_5.get())));
        }
    }

    public static void grantElderAdvancement(ServerPlayer player) {
        AdvancementHolder adv = player.server.getAdvancements().get(ELDER_ADVANCEMENT);
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criterion);
            }
        }
    }
}
