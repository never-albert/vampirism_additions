package com.never_albert.vampirismadditions.bloodmoon;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.core.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class BloodMoonEvents {
    private static boolean spawningExtra = false;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        BloodMoonData data = BloodMoonData.get(overworld);
        boolean isNight = BloodMoonManager.isNight(overworld);

        if (data.isActive() && !isNight) {
            BloodMoonManager.stop(overworld);
            return;
        }

        if (isNight && !data.isActive()) {
            long currentDay = Math.floorDiv(overworld.getDayTime(), 24000L);
            if (data.isPendingNextNight()) {
                data.setPendingNextNight(false);
                data.setLastNightChecked(currentDay);
                BloodMoonManager.start(overworld);
            } else if (data.getLastNightChecked() != currentDay) {
                boolean firstLoadMidNight = data.getLastNightChecked() == -1L
                    && Math.floorMod(overworld.getDayTime(), 24000L) > 13500L;
                data.setLastNightChecked(currentDay);
                if (!firstLoadMidNight && overworld.getRandom().nextDouble() * 100.0D < data.getChance()) {
                    BloodMoonManager.start(overworld);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!BloodMoonManager.isActive(level)) return;
        if (!BloodMoonManager.isVampire(entity)) return;

        // Near a Sealed Chest, Blood Moon buffs are suppressed for vampire players (still active on Barons & mobs!)
        if (entity instanceof Player
            && com.never_albert.vampirismadditions.rift.BloodRiftManager.isNearSealedRift(
                level, entity.blockPosition(), com.never_albert.vampirismadditions.rift.BloodRiftManager.SEALED_SUPPRESSION_RADIUS)) {
            stripBloodMoonBuff(entity, MobEffects.HEALTH_BOOST);
            stripBloodMoonBuff(entity, MobEffects.FIRE_RESISTANCE);
            stripBloodMoonBuff(entity, MobEffects.DAMAGE_BOOST);
            stripBloodMoonBuff(entity, MobEffects.REGENERATION);
            stripBloodMoonBuff(entity, MobEffects.MOVEMENT_SPEED);
            return;
        }

        double ratio = BloodMoonData.get(level).getEffectsRatio();
        applyBuff(entity, MobEffects.HEALTH_BOOST, (int) (0.2D * ratio));
        applyBuff(entity, MobEffects.FIRE_RESISTANCE, (int) (1.0D * ratio));
        applyBuff(entity, MobEffects.DAMAGE_BOOST, (int) (0.1D * ratio));
        applyBuff(entity, MobEffects.REGENERATION, (int) (0.3D * ratio));
        applyBuff(entity, MobEffects.MOVEMENT_SPEED, (int) (0.8D * ratio));
    }

    private static void stripBloodMoonBuff(LivingEntity entity, MobEffect effect) {
        MobEffectInstance current = entity.getEffect(effect);
        if (current != null && !current.isVisible() && !current.isAmbient() && current.getDuration() <= 125) {
            entity.removeEffect(effect);
        }
    }

    private static void applyBuff(LivingEntity entity, MobEffect effect, int amplifier) {
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getDuration() < 40) {
            entity.addEffect(new MobEffectInstance(effect, 120, Math.max(0, amplifier), false, false));
        }
    }

    @SubscribeEvent
    public static void onPlayerSleep(PlayerSleepInBedEvent event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!BloodMoonManager.isActive(level)) return;

        event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(
                Component.translatable("message.vampirism_additions.bloodmoon.no_sleep"), true);
            level.playSound(null, event.getPos(), SoundEvents.ENDERMAN_STARE, SoundSource.PLAYERS, 0.4F, 0.8F);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (spawningExtra) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!BloodMoonManager.isActive(level)) return;
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;

        Mob mob = event.getEntity();
        if (!(mob instanceof Enemy) || BloodMoonManager.isVampire(mob)) return;

        BloodMoonData data = BloodMoonData.get(level);
        if (level.getRandom().nextDouble() >= data.getExtraSpawnChance()) return;

        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        spawningExtra = true;
        try {
            Mob vampire = ModEntities.VAMPIRE.get().create(level);
            if (vampire != null) {
                vampire.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
                vampire.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
                level.addFreshEntity(vampire);
            }
        } finally {
            spawningExtra = false;
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!BloodMoonManager.isActive(level)) return;
        if (!BloodMoonManager.isVampire(entity)) return;

        double multiplier = BloodMoonData.get(level).getLootMultiplier();
        if (multiplier <= 1.0D) return;

        List<ItemEntity> extraDrops = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() instanceof ArmorItem || stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem) {
                continue;
            }
            int extraCount = (int) Math.round(stack.getCount() * (multiplier - 1.0D));
            if (extraCount > 0) {
                ItemStack bonus = stack.copy();
                bonus.setCount(extraCount);
                extraDrops.add(new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), bonus));
            }
        }
        event.getDrops().addAll(extraDrops);
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) return;
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!BloodMoonManager.isActive(level)) return;
        if (!BloodMoonManager.isVampire(entity)) return;

        double multiplier = BloodMoonData.get(level).getXpMultiplier();
        if (multiplier > 1.0D) {
            event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * multiplier));
        }
    }
}
