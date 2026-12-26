package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.BasicVampireEntity;
import de.teamlapen.vampirism.entity.vampire.VampireBaronEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class RetroFeaturesEvents {
    private static final String TAG_PITCHFORK_ANGRY = "vampirism_additions_pitchfork_angry";
    private static final String TAG_PITCHFORK_TARGET = "vampirism_additions_pitchfork_target";
    private static final String TAG_PITCHFORK_COOLDOWN = "vampirism_additions_pitchfork_cd";
    private static final ResourceLocation ELDER_ADVANCEMENT =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "elder");

    /**
     * Upgrade Baron level 5 (entityLevel == 4) to Baron level 6 (entityLevel == 5)
     * by right-clicking with a Vampire Book.
     */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof VampireBaronEntity baron)) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(de.teamlapen.vampirism.core.ModItems.VAMPIRE_BOOK.get())) return;
        if (baron.getEntityLevel() != 4) return;

        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            baron.setEntityLevel(5);
            AttributeInstance maxHp = baron.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.setBaseValue(Math.max(maxHp.getBaseValue() * 1.4D, 160.0D));
                baron.setHealth(baron.getMaxHealth());
            }
            AttributeInstance dmg = baron.getAttribute(Attributes.ATTACK_DAMAGE);
            if (dmg != null) {
                dmg.setBaseValue(dmg.getBaseValue() + 4.0D);
            }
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

    /**
     * Old 1.7.10 angry villagers with pitchforks when a vampire attacks a villager.
     */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Villager victim)) return;
        if (victim.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;

        boolean isVampire = VampirePlayer.getOpt(attacker).map(v -> v.getLevel() > 0).orElse(false);
        if (!isVampire) return;

        List<Villager> nearby = victim.level().getEntitiesOfClass(
            Villager.class, victim.getBoundingBox().inflate(16.0D), v -> v.isAlive() && !v.isBaby());

        int armed = 0;
        for (Villager v : nearby) {
            if (armed >= 3) break;
            if (!v.getPersistentData().getBoolean(TAG_PITCHFORK_ANGRY)) {
                v.getPersistentData().putBoolean(TAG_PITCHFORK_ANGRY, true);
                v.getPersistentData().putUUID(TAG_PITCHFORK_TARGET, attacker.getUUID());
                v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.PITCHFORK.get()));
                v.setDropChance(EquipmentSlot.MAINHAND, 1.0F);
                armed++;
            } else {
                v.getPersistentData().putUUID(TAG_PITCHFORK_TARGET, attacker.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onVillagerTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) return;
        if (!(villager.level() instanceof ServerLevel level)) return;
        if (!villager.getPersistentData().getBoolean(TAG_PITCHFORK_ANGRY)) return;
        if (!villager.getPersistentData().hasUUID(TAG_PITCHFORK_TARGET)) return;

        UUID targetId = villager.getPersistentData().getUUID(TAG_PITCHFORK_TARGET);
        Player target = level.getPlayerByUUID(targetId);
        if (target == null || !target.isAlive() || target.isCreative() || target.isSpectator()
            || villager.distanceToSqr(target) > 32.0D * 32.0D) {
            villager.getPersistentData().remove(TAG_PITCHFORK_ANGRY);
            villager.getPersistentData().remove(TAG_PITCHFORK_TARGET);
            return;
        }

        villager.getLookControl().setLookAt(target, 30.0F, 30.0F);
        villager.getNavigation().moveTo(target, 0.75D);

        int cd = villager.getPersistentData().getInt(TAG_PITCHFORK_COOLDOWN);
        if (cd > 0) {
            villager.getPersistentData().putInt(TAG_PITCHFORK_COOLDOWN, cd - 1);
        } else if (villager.distanceToSqr(target) <= 4.5D) {
            villager.swing(InteractionHand.MAIN_HAND);
            target.hurt(villager.damageSources().mobAttack(villager), 6.0F);
            villager.getPersistentData().putInt(TAG_PITCHFORK_COOLDOWN, 20);
        }
    }

    /**
     * Drops:
     * - Weak Vampire Fang from Basic Vampires (35% chance)
     * - Pure Blood 6 from Baron level 6 (100% chance)
     * - Pitchfork guaranteed from angry villagers
     */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;

        if (entity instanceof BasicVampireEntity && entity.getRandom().nextFloat() < 0.35F) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.WEAK_VAMPIRE_FANG.get())));
        } else if (entity instanceof VampireBaronEntity baron && baron.getEntityLevel() >= 5) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.PURE_BLOOD_5.get())));
        }
    }

    public static void grantElderAdvancement(ServerPlayer player) {
        Advancement adv = player.server.getAdvancements().getAdvancement(ELDER_ADVANCEMENT);
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criterion);
            }
        }
    }
}
