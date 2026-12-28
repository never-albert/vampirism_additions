package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import de.teamlapen.vampirism.api.items.IFactionExclusiveItem;
import de.teamlapen.vampirism.entity.ExtendedCreature;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of Vampirism 1.7.10 ItemLeechSword.
 * Exclusive to vampires (matches Heartseeker / VampireSwordItem behavior).
 * Absorbs blood into CustomData NBT (0..100) when killing creatures and does not lose durability.
 */
public class LeechSwordItem extends SwordItem implements IFactionExclusiveItem {
    public static final int MAX_BLOOD = 100;
    public static final String TAG_BLOOD = "blood";

    public LeechSwordItem(Item.Properties properties) {
        super(Tiers.IRON, properties.stacksTo(1).attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F)));
    }

    public static int getBlood(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        return data.copyTag().getInt(TAG_BLOOD);
    }

    public static void setBlood(ItemStack stack, int amount) {
        if (stack.isEmpty()) return;
        int clamped = Math.max(0, Math.min(MAX_BLOOD, amount));
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag tag = existing.copyTag();
        tag.putInt(TAG_BLOOD, clamped);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Nullable
    @Override
    public IFaction<?> getExclusiveFaction(@NotNull ItemStack stack) {
        return VReference.VAMPIRE_FACTION;
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        return !Helper.isVampire(entity);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return !Helper.isVampire(player);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!Helper.isVampire(attacker)) {
            return false;
        }
        if (!target.level().isClientSide && target.getHealth() <= 0.0F && target instanceof PathfinderMob mob) {
            int gained = ExtendedCreature.getSafe(mob)
                .map(ExtendedCreature::getBlood)
                .orElse(0);
            if (gained > 0) {
                setBlood(stack, getBlood(stack) + gained);
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int blood = getBlood(stack);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.leech_sword.blood", blood, MAX_BLOOD)
            .withStyle(ChatFormatting.RED));
        super.appendHoverText(stack, context, tooltip, flag);
        this.addFactionToolTips(stack, context, tooltip, flag, VampirismMod.proxy.getClientPlayer());
    }

    @Override
    public boolean canAttackBlock(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player) {
        return !player.isCreative();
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
