package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.core.ModFluids;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 1:1 backport of Vampirism 26.1.2 Blood Syringe (NeoForge 1.21.1).
 * Holds 100 mB (1 blood level) of blood. Can be poured into fluid tanks (blood container, altar, infuser)
 * by right-clicking, crafted into Blood Bottles, or drunk directly by vampires. Returns an Empty Syringe.
 */
public class FilledBloodSyringeItem extends Item {
    public static final int BLOOD_LEVELS = 1;
    public static final int FLUID_AMOUNT = BLOOD_LEVELS * VReference.FOOD_TO_FLUID_BLOOD;

    public FilledBloodSyringeItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public boolean hasCraftingRemainingItem(@NotNull ItemStack stack) {
        return true;
    }

    @Override
    public @NotNull ItemStack getCraftingRemainingItem(@NotNull ItemStack stack) {
        return new ItemStack(ModItems.SYRINGE_EMPTY.get());
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Level level = context.getLevel();
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, context.getClickedPos(), context.getClickedFace());
        if (handler == null) {
            handler = level.getCapability(Capabilities.FluidHandler.BLOCK, context.getClickedPos(), null);
        }
        if (handler != null) {
            FluidStack blood = new FluidStack(ModFluids.BLOOD.get(), FLUID_AMOUNT);
            int simulated = handler.fill(blood, IFluidHandler.FluidAction.SIMULATE);
            if (simulated >= FLUID_AMOUNT) {
                if (!level.isClientSide()) {
                    handler.fill(blood, IFluidHandler.FluidAction.EXECUTE);
                    level.playSound(null, context.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.7F, 1.2F);
                    Player player = context.getPlayer();
                    if (player != null && !player.getAbilities().instabuild) {
                        ItemStack stack = context.getItemInHand();
                        ItemStack empty = new ItemStack(ModItems.SYRINGE_EMPTY.get());
                        if (stack.getCount() == 1) {
                            player.setItemInHand(context.getHand(), empty);
                        } else {
                            stack.shrink(1);
                            if (!player.getInventory().add(empty)) {
                                player.drop(empty, false);
                            }
                        }
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useOn(context);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (Helper.isVampire(player)) {
            boolean needs = VampirePlayer.getOpt(player).map(vp -> vp.getBloodStats().needsBlood()).orElse(false);
            if (needs) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (entity instanceof Player player && Helper.isVampire(player)) {
            if (!level.isClientSide()) {
                VampirePlayer.getOpt(player).ifPresent(vp ->
                    vp.drinkBlood(BLOOD_LEVELS, 0.8F, false, new DrinkBloodContext(stack))
                );
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 1.15F);
            }
            if (!player.getAbilities().instabuild) {
                ItemStack empty = new ItemStack(ModItems.SYRINGE_EMPTY.get());
                if (stack.getCount() == 1) {
                    return empty;
                }
                stack.shrink(1);
                if (!player.getInventory().add(empty)) {
                    player.drop(empty, false);
                }
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 16;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.vampirism_additions.syringe_blood").withStyle(ChatFormatting.GRAY));
    }
}
