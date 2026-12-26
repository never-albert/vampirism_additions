package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.entity.ExtendedCreature;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 1.7.10 ItemLeechSword.
 * Absorbs blood into NBT (0..100) when killing creatures.
 */
public class LeechSwordItem extends SwordItem {
    public static final int MAX_BLOOD = 100;
    public static final String TAG_BLOOD = "blood";

    public LeechSwordItem(Properties properties) {
        super(Tiers.IRON, 3, -2.4F, properties.stacksTo(1));
    }

    public static int getBlood(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 0;
        return stack.getTag().getInt(TAG_BLOOD);
    }

    public static void setBlood(ItemStack stack, int amount) {
        if (stack.isEmpty()) return;
        int clamped = Math.max(0, Math.min(MAX_BLOOD, amount));
        stack.getOrCreateTag().putInt(TAG_BLOOD, clamped);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && target.getHealth() <= 0.0F && target instanceof PathfinderMob mob) {
            int gained = ExtendedCreature.getSafe(mob)
                .map(ext -> ext.getBlood())
                .orElse(0);
            if (gained > 0) {
                setBlood(stack, getBlood(stack) + gained);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int blood = getBlood(stack);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.leech_sword.blood", blood, MAX_BLOOD)
            .withStyle(ChatFormatting.RED));
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }
}
