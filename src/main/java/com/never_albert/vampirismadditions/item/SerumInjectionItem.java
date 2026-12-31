package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.effects.VampirismPotion;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 SerumInjectionItem (Forge 1.20.1).
 */
public class SerumInjectionItem extends Item {
    public static final float DURATION_SCALE = 0.25F;
    public static final int USE_COOLDOWN_TICKS = 8 * 20;
    public static final int EXPOSED_DURATION_TICKS = 100;

    private static final Set<ResourceLocation> BLOCKED_POTIONS = Set.of(
        new ResourceLocation("minecraft", "healing"),
        new ResourceLocation("minecraft", "strong_healing"),
        new ResourceLocation("minecraft", "turtle_master"),
        new ResourceLocation("minecraft", "strong_turtle_master"),
        new ResourceLocation("minecraft", "long_turtle_master"),
        new ResourceLocation("vampirism", "very_strong_healing")
    );

    public SerumInjectionItem(Properties properties) {
        super(properties
            .stacksTo(4)
            .craftRemainder(de.teamlapen.vampirism.core.ModItems.INJECTION_EMPTY.get()));
    }

    public static boolean isBlockedPotion(Potion potion) {
        if (potion instanceof VampirismPotion.HunterPotion) return true;
        ResourceLocation key = BuiltInRegistries.POTION.getKey(potion);
        return key != null && BLOCKED_POTIONS.contains(key);
    }

    @Override
    public @NotNull ItemStack getDefaultInstance() {
        return PotionUtils.setPotion(super.getDefaultInstance(), Potions.WATER);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.pass(stack);
        }
        List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
        for (MobEffectInstance effect : effects) {
            if (effect.getEffect().isInstantenous()) {
                effect.getEffect().applyInstantenousEffect(player, player, player, effect.getAmplifier(), 1.0D);
            } else {
                int scaledDur = Math.max(1, Math.round(effect.getDuration() * DURATION_SCALE));
                player.addEffect(new MobEffectInstance(
                    effect.getEffect(),
                    scaledDur,
                    effect.getAmplifier(),
                    effect.isAmbient(),
                    effect.isVisible(),
                    effect.showIcon()
                ));
            }
        }
        player.addEffect(new MobEffectInstance(ModEffects.EXPOSED.get(), EXPOSED_DURATION_TICKS));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.never_albert.vampirismadditions.event.DevBackportEvents.grantAdvancement(sp, "hunter/mainline");
            boolean harmful = false;
            for (MobEffectInstance effect : effects) {
                if (effect.getEffect().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
                    harmful = true;
                    break;
                }
            }
            if (harmful) {
                com.never_albert.vampirismadditions.event.DevBackportEvents.grantAdvancement(sp, "hunter/worth_it");
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.7F, 1.5F);
        player.getCooldowns().addCooldown(this, USE_COOLDOWN_TICKS);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PotionUtils.addPotionTooltip(stack, tooltip, DURATION_SCALE);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.serum_injection")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
