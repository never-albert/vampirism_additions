package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.effects.VampirismPotion;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 SerumInjectionItem (NeoForge 1.21.1).
 * Stacks to 4; craftRemainder = empty syringe (not returned on use);
 * 8-second cooldown (160 ticks); 25% potion duration; applies Exposed for 100 ticks.
 */
public class SerumInjectionItem extends Item {
    public static final float DURATION_SCALE = 0.25F;
    public static final int USE_COOLDOWN_TICKS = 8 * 20;
    public static final int EXPOSED_DURATION_TICKS = 100;

    private static final Set<ResourceLocation> BLOCKED_POTIONS = Set.of(
        ResourceLocation.withDefaultNamespace("healing"),
        ResourceLocation.withDefaultNamespace("strong_healing"),
        ResourceLocation.withDefaultNamespace("turtle_master"),
        ResourceLocation.withDefaultNamespace("strong_turtle_master"),
        ResourceLocation.withDefaultNamespace("long_turtle_master"),
        ResourceLocation.fromNamespaceAndPath("vampirism", "very_strong_healing")
    );

    public SerumInjectionItem(Properties properties) {
        super(properties
            .stacksTo(4)
            .craftRemainder(de.teamlapen.vampirism.core.ModItems.INJECTION_EMPTY.get())
            .component(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
    }

    public static boolean isBlockedPotion(Holder<Potion> potion) {
        if (potion.value() instanceof VampirismPotion.HunterPotion) return true;
        return potion.unwrapKey().map(k -> BLOCKED_POTIONS.contains(k.location())).orElse(false);
    }

    @Override
    public @NotNull ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER));
        return stack;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.pass(stack);
        }
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.getEffect().value().isInstantenous()) {
                effect.getEffect().value().applyInstantenousEffect(player, player, player, effect.getAmplifier(), 1.0D);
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
        player.addEffect(new MobEffectInstance(ModEffects.EXPOSED, EXPOSED_DURATION_TICKS));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.never_albert.vampirismadditions.event.DevBackportEvents.grantAdvancement(sp, "hunter/mainline");
            boolean harmful = false;
            for (MobEffectInstance effect : contents.getAllEffects()) {
                if (effect.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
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
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        contents.addPotionTooltip(tooltip::add, DURATION_SCALE, context.tickRate());
        tooltip.add(Component.translatable("tooltip.vampirism_additions.serum_injection")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
