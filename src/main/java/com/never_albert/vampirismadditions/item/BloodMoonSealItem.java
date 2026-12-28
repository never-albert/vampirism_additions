package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.bloodmoon.BloodMoonData;
import com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Blood Moon Seal (Forge 1.20.1).
 * Right-click to summon a Blood Moon immediately if it is night,
 * or schedule it for the upcoming night if it is day.
 */
public class BloodMoonSealItem extends Item {
    public BloodMoonSealItem(Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.RARE));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.fail(stack);
        }
        ServerLevel overworld = serverLevel.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return InteractionResultHolder.fail(stack);
        }

        BloodMoonData data = BloodMoonData.get(overworld);
        if (data.isActive()) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.blood_moon_seal.already_active")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (data.isPendingNextNight()) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.blood_moon_seal.already_scheduled")
                .withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }

        if (BloodMoonManager.isNight(overworld)) {
            BloodMoonManager.start(overworld);
        } else {
            data.setPendingNextNight(true);
            player.displayClientMessage(Component.translatable("message.vampirism_additions.blood_moon_seal.scheduled")
                .withStyle(ChatFormatting.DARK_RED), true);
            level.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2F, 0.7F);
        }

        serverLevel.sendParticles(new DustParticleOptions(new Vector3f(0.85F, 0.05F, 0.08F), 1.3F),
            player.getX(), player.getY() + 1.1D, player.getZ(), 28, 0.55D, 0.6D, 0.55D, 0.03D);
        serverLevel.sendParticles(ParticleTypes.SOUL,
            player.getX(), player.getY() + 1.0D, player.getZ(), 10, 0.4D, 0.5D, 0.4D, 0.02D);

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.blood_moon_seal")
            .withStyle(ChatFormatting.DARK_RED));
    }
}
