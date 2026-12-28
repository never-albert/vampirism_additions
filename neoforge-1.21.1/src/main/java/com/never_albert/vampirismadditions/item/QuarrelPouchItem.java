package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.items.IVampirismCrossbowArrow;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Backport of Vampirism 2.0 Quarrel Pouch (NeoForge 1.21.1).
 * Holds up to 256 crossbow bolts/arrows and automatically supplies crossbows.
 */
public class QuarrelPouchItem extends Item {
    public static final int MAX_ITEMS = 256;
    private static final String TAG_ITEMS = "QuarrelPouchItems";
    private static final int BAR_COLOR = FastColor.ARGB32.color(255, 112, 135, 255);
    private static final int FULL_BAR_COLOR = FastColor.ARGB32.color(255, 255, 85, 85);

    public QuarrelPouchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isBoltOrArrow(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof IVampirismCrossbowArrow<?> || stack.getItem() instanceof ArrowItem);
    }

    public static List<ItemStack> getStored(ItemStack pouch, HolderLookup.Provider registries) {
        List<ItemStack> list = new ArrayList<>();
        CustomData cd = pouch.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return list;
        CompoundTag tag = cd.copyTag();
        if (!tag.contains(TAG_ITEMS, Tag.TAG_LIST)) return list;
        ListTag itemsTag = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < itemsTag.size(); i++) {
            ItemStack parsed = ItemStack.parseOptional(registries, itemsTag.getCompound(i));
            if (!parsed.isEmpty()) list.add(parsed);
        }
        return list;
    }

    public static void setStored(ItemStack pouch, List<ItemStack> items, HolderLookup.Provider registries) {
        ListTag listTag = new ListTag();
        int total = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                listTag.add(s.save(registries));
                total += s.getCount();
            }
        }
        int finalTotal = total;
        CustomData.update(DataComponents.CUSTOM_DATA, pouch, tag -> {
            tag.put(TAG_ITEMS, listTag);
            tag.putInt("QuarrelTotal", finalTotal);
        });
    }

    public static int getTotalCount(ItemStack pouch) {
        CustomData cd = pouch.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return 0;
        return cd.copyTag().getInt("QuarrelTotal");
    }

    public static float getFullnessTier(ItemStack pouch) {
        int count = getTotalCount(pouch);
        if (count <= 0) return 0.0F;
        if (count < MAX_ITEMS / 3) return 1.0F;
        if (count < (MAX_ITEMS * 2) / 3) return 2.0F;
        return 3.0F;
    }

    public static boolean tryInsert(ItemStack pouch, ItemStack toAdd, HolderLookup.Provider registries) {
        if (!isBoltOrArrow(toAdd)) return false;
        int currentTotal = getTotalCount(pouch);
        int space = MAX_ITEMS - currentTotal;
        if (space <= 0) return false;

        List<ItemStack> stored = getStored(pouch, registries);
        int toMove = Math.min(space, toAdd.getCount());
        int remaining = toMove;

        for (ItemStack existing : stored) {
            if (ItemStack.isSameItemSameComponents(existing, toAdd) && existing.getCount() < existing.getMaxStackSize()) {
                int add = Math.min(remaining, existing.getMaxStackSize() - existing.getCount());
                existing.grow(add);
                remaining -= add;
                if (remaining <= 0) break;
            }
        }
        while (remaining > 0) {
            int add = Math.min(remaining, toAdd.getMaxStackSize());
            ItemStack copy = toAdd.copy();
            copy.setCount(add);
            stored.add(copy);
            remaining -= add;
        }
        toAdd.shrink(toMove);
        setStored(pouch, stored, registries);
        return true;
    }

    public static ItemStack extractStack(ItemStack pouch, HolderLookup.Provider registries) {
        List<ItemStack> stored = getStored(pouch, registries);
        if (stored.isEmpty()) return ItemStack.EMPTY;
        ItemStack first = stored.remove(0);
        setStored(pouch, stored, registries);
        return first;
    }

    public static ItemStack extractOne(ItemStack pouch, HolderLookup.Provider registries) {
        List<ItemStack> stored = getStored(pouch, registries);
        if (stored.isEmpty()) return ItemStack.EMPTY;
        ItemStack first = stored.get(0);
        ItemStack one = first.split(1);
        if (first.isEmpty()) stored.remove(0);
        setStored(pouch, stored, registries);
        return one;
    }

    @Override
    public boolean overrideOtherStackedOnMe(@NotNull ItemStack pouch, @NotNull ItemStack other, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player, @NotNull SlotAccess access) {
        if (pouch.getCount() != 1) return false;
        HolderLookup.Provider reg = player.registryAccess();
        if (action == ClickAction.PRIMARY && !other.isEmpty() && isBoltOrArrow(other)) {
            if (tryInsert(pouch, other, reg)) {
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
                return true;
            }
        } else if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack extracted = extractStack(pouch, reg);
            if (!extracted.isEmpty()) {
                access.set(extracted);
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean overrideStackedOnOther(@NotNull ItemStack pouch, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player) {
        if (pouch.getCount() != 1) return false;
        HolderLookup.Provider reg = player.registryAccess();
        ItemStack slotItem = slot.getItem();
        if (action == ClickAction.PRIMARY && !slotItem.isEmpty() && isBoltOrArrow(slotItem)) {
            if (tryInsert(pouch, slotItem, reg)) {
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
                return true;
            }
        } else if (action == ClickAction.SECONDARY && slotItem.isEmpty()) {
            ItemStack extracted = extractStack(pouch, reg);
            if (!extracted.isEmpty()) {
                ItemStack leftover = slot.safeInsert(extracted);
                if (!leftover.isEmpty()) tryInsert(pouch, leftover, reg);
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
                return true;
            }
        }
        return false;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack pouch = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            ItemStack extracted = extractStack(pouch, level.registryAccess());
            if (!extracted.isEmpty()) {
                if (!player.getInventory().add(extracted)) {
                    player.drop(extracted, true);
                }
                player.playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.8F, 1.0F);
                return InteractionResultHolder.sidedSuccess(pouch, false);
            }
        }
        return InteractionResultHolder.pass(pouch);
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return getTotalCount(stack) > 0;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.min(13, (int) Math.ceil((getTotalCount(stack) / (float) MAX_ITEMS) * 13.0F));
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return getTotalCount(stack) >= MAX_ITEMS ? FULL_BAR_COLOR : BAR_COLOR;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        int count = getTotalCount(stack);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.quarrel_pouch.count", count, MAX_ITEMS)
            .withStyle(count >= MAX_ITEMS ? ChatFormatting.RED : ChatFormatting.AQUA));
        if (context.registries() != null) {
            List<ItemStack> stored = getStored(stack, context.registries());
            for (int i = 0; i < Math.min(4, stored.size()); i++) {
                ItemStack s = stored.get(i);
                tooltip.add(Component.literal("  " + s.getCount() + "x ").append(s.getHoverName()).withStyle(ChatFormatting.GRAY));
            }
        }
        tooltip.add(Component.translatable("tooltip.vampirism_additions.quarrel_pouch.hint")
            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
