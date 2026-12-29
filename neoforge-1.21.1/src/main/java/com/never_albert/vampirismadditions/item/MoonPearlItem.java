package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Moon Pearl inspired by Howling Moon 1.12.2 (NeoForge 1.21.1).
 * - For non-werewolves: passively senses nearby werewolves while held, and RMB pulses a 32-block lunar reveal.
 * - For werewolves: RMB invokes Lunar Surge (Strength II, Speed II, Regeneration I, Resistance I for 15s, 90s cooldown).
 */
public class MoonPearlItem extends Item {
    private static final double PASSIVE_DETECT_RADIUS = 24.0D;
    private static final double ACTIVE_DETECT_RADIUS = 32.0D;
    private static final int SURGE_DURATION_TICKS = 15 * 20;
    private static final int SURGE_COOLDOWN_TICKS = 90 * 20;
    private static final int DETECT_COOLDOWN_TICKS = 10 * 20;

    public MoonPearlItem(Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.RARE));
    }

    public static boolean isWerewolf(LivingEntity entity) {
        IFaction<?> faction = VampirismAPI.factionRegistry().getFaction(entity);
        return faction != null && faction.getID() != null && faction.getID().getPath().contains("werewolf");
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player player) || isWerewolf(player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held || player.tickCount % 30 != 0) return;

        AABB box = player.getBoundingBox().inflate(PASSIVE_DETECT_RADIUS);
        List<LivingEntity> wolves = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
            e -> e != player && e.isAlive() && !e.isSpectator() && isWerewolf(e)
                && e.distanceToSqr(player) <= PASSIVE_DETECT_RADIUS * PASSIVE_DETECT_RADIUS);

        if (!wolves.isEmpty()) {
            for (LivingEntity w : wolves) {
                w.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, true, false, false));
                serverLevel.sendParticles(ParticleTypes.GLOW,
                    w.getX(), w.getY() + w.getBbHeight() * 0.6D, w.getZ(),
                    4, 0.3D, 0.4D, 0.3D, 0.02D);
            }
            if (player.tickCount % 120 == 0) {
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.7F, 1.35F);
                player.displayClientMessage(Component.translatable("message.vampirism_additions.moon_pearl.sensed", wolves.size())
                    .withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        if (isWerewolf(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, SURGE_DURATION_TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SURGE_DURATION_TICKS, 1));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, SURGE_DURATION_TICKS, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SURGE_DURATION_TICKS, 0));

            serverLevel.playSound(null, player.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1.1F, 0.8F);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75F, 1.45F);
            for (int i = 0; i < 24; i++) {
                double a = (Math.PI * 2.0D * i) / 24.0D;
                serverLevel.sendParticles(ParticleTypes.GLOW,
                    player.getX() + Math.cos(a) * 1.4D, player.getY() + 1.0D, player.getZ() + Math.sin(a) * 1.4D,
                    2, 0.08D, 0.25D, 0.08D, 0.03D);
            }
            player.displayClientMessage(Component.translatable("message.vampirism_additions.moon_pearl.surge")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
            if (!player.getAbilities().instabuild) {
                player.getCooldowns().addCooldown(this, SURGE_COOLDOWN_TICKS);
            }
            return InteractionResultHolder.success(stack);
        }

        // Non-werewolf active lunar reveal pulse
        AABB box = player.getBoundingBox().inflate(ACTIVE_DETECT_RADIUS);
        List<LivingEntity> wolves = serverLevel.getEntitiesOfClass(LivingEntity.class, box,
            e -> e != player && e.isAlive() && !e.isSpectator() && isWerewolf(e)
                && e.distanceToSqr(player) <= ACTIVE_DETECT_RADIUS * ACTIVE_DETECT_RADIUS);

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.25F);
        serverLevel.sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.1D, player.getZ(), 18, 0.6D, 0.4D, 0.6D, 0.04D);

        if (wolves.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.moon_pearl.none")
                .withStyle(ChatFormatting.GRAY), true);
        } else {
            for (LivingEntity w : wolves) {
                w.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, true, true));
                serverLevel.sendParticles(ParticleTypes.GLOW,
                    w.getX(), w.getY() + w.getBbHeight() * 0.6D, w.getZ(),
                    14, 0.35D, 0.5D, 0.35D, 0.05D);
            }
            player.displayClientMessage(Component.translatable("message.vampirism_additions.moon_pearl.revealed", wolves.size())
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
        }
        if (!player.getAbilities().instabuild) {
            player.getCooldowns().addCooldown(this, DETECT_COOLDOWN_TICKS);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.moon_pearl.hunter").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.moon_pearl.werewolf").withStyle(ChatFormatting.GRAY));
    }
}
