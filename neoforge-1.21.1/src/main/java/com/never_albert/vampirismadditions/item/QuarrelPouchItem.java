package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.items.IVampirismCrossbowArrow;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 Quarrel Pouch (NeoForge 1.21.1).
 * Holds up to 256 Vampirism crossbow quarrels, directly feeds non-tech Hunter crossbows,
 * drops stored quarrels on hold-RMB (bundle timing) and on item destruction.
 */
public class QuarrelPouchItem extends Item {
    public static final int MAX_ITEMS = 256;
    private static final int TICKS_AFTER_FIRST_THROW = 10;
    private static final int TICKS_BETWEEN_THROWS = 2;
    private static final int TICKS_MAX_THROW_DURATION = 200;
    private static final String TAG_ITEMS = "QuarrelPouchItems";
    private static final String TAG_ITEM_IDS = "QuarrelItemIds";
    private static final int BAR_COLOR = FastColor.ARGB32.color(255, 112, 135, 255);
    private static final int FULL_BAR_COLOR = FastColor.ARGB32.color(255, 255, 85, 85);

    public QuarrelPouchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isQuarrel(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IVampirismCrossbowArrow<?>;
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
        ListTag idList = new ListTag();
        int total = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                listTag.add(s.save(registries));
                idList.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
                total += s.getCount();
            }
        }
        int finalTotal = total;
        CustomData.update(DataComponents.CUSTOM_DATA, pouch, tag -> {
            tag.put(TAG_ITEMS, listTag);
            tag.put(TAG_ITEM_IDS, idList);
            tag.putInt("QuarrelTotal", finalTotal);
        });
    }

    public static int getTotalCount(ItemStack pouch) {
        CustomData cd = pouch.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return 0;
        return cd.copyTag().getInt("QuarrelTotal");
    }

    public static boolean hasMatchingQuarrel(ItemStack pouch, @Nullable Item selectedAmmo) {
        int total = getTotalCount(pouch);
        if (total <= 0) return false;
        if (selectedAmmo == null) return true;
        CustomData cd = pouch.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return false;
        CompoundTag tag = cd.copyTag();
        ResourceLocation wantedId = BuiltInRegistries.ITEM.getKey(selectedAmmo);
        String wantedStr = wantedId.toString();
        if (tag.contains(TAG_ITEM_IDS, Tag.TAG_LIST)) {
            ListTag ids = tag.getList(TAG_ITEM_IDS, Tag.TAG_STRING);
            for (int i = 0; i < ids.size(); i++) {
                if (wantedStr.equals(ids.getString(i))) return true;
            }
            return false;
        }
        // Fallback for pouches created before TAG_ITEM_IDS existed
        if (tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            ListTag itemsTag = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
            for (int i = 0; i < itemsTag.size(); i++) {
                if (wantedStr.equals(itemsTag.getCompound(i).getString("id"))) return true;
            }
        }
        return false;
    }

    public static float getFullnessTier(ItemStack pouch) {
        int count = getTotalCount(pouch);
        if (count <= 0) return 0.0F;
        if (count < MAX_ITEMS / 3) return 1.0F;
        if (count < (MAX_ITEMS * 2) / 3) return 2.0F;
        return 3.0F;
    }

    public static boolean tryInsert(ItemStack pouch, ItemStack toAdd, HolderLookup.Provider registries) {
        if (!isQuarrel(toAdd)) return false;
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
        return extractMatching(pouch, null, registries);
    }

    public static ItemStack peekMatching(ItemStack pouch, @Nullable Item selectedAmmo, HolderLookup.Provider registries) {
        List<ItemStack> stored = getStored(pouch, registries);
        for (ItemStack s : stored) {
            if (!s.isEmpty() && (selectedAmmo == null || s.is(selectedAmmo))) {
                return s.copyWithCount(1);
            }
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack extractMatching(ItemStack pouch, @Nullable Item selectedAmmo, HolderLookup.Provider registries) {
        List<ItemStack> stored = getStored(pouch, registries);
        for (int i = 0; i < stored.size(); i++) {
            ItemStack s = stored.get(i);
            if (!s.isEmpty() && (selectedAmmo == null || s.is(selectedAmmo))) {
                ItemStack one = s.split(1);
                if (s.isEmpty()) stored.remove(i);
                setStored(pouch, stored, registries);
                return one;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack pouch = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.sidedSuccess(pouch, level.isClientSide());
    }

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int remainingTicks) {
        if (entity instanceof Player player && !level.isClientSide()) {
            int useDuration = this.getUseDuration(stack, entity);
            boolean firstTick = remainingTicks == useDuration;
            if (firstTick || (remainingTicks < useDuration - TICKS_AFTER_FIRST_THROW && remainingTicks % TICKS_BETWEEN_THROWS == 0)) {
                dropContent(level, player, stack);
            }
        }
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return TICKS_MAX_THROW_DURATION;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onDestroyed(@NotNull ItemEntity entity) {
        ItemStack pouch = entity.getItem();
        if (getTotalCount(pouch) > 0) {
            List<ItemStack> contents = getStored(pouch, entity.level().registryAccess());
            setStored(pouch, List.of(), entity.level().registryAccess());
            ItemUtils.onContainerDestroyed(entity, contents);
        }
    }

    private void dropContent(Level level, Player player, ItemStack stack) {
        ItemStack removed = extractOne(stack, level.registryAccess());
        if (removed.isEmpty()) return;
        playRemoveOneSound(player);
        player.drop(removed, true);
        playDropContentsSound(level, player);
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public boolean overrideOtherStackedOnMe(@NotNull ItemStack pouch, @NotNull ItemStack other, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player, @NotNull SlotAccess access) {
        if (pouch.getCount() != 1) return false;
        if (action == ClickAction.PRIMARY && other.isEmpty()) return false;
        HolderLookup.Provider reg = player.registryAccess();
        if (action == ClickAction.PRIMARY && !other.isEmpty()) {
            if (tryInsert(pouch, other, reg)) {
                playInsertSound(player);
            } else {
                playInsertFailSound(player);
            }
            broadcastChangesOnContainerMenu(player);
            return true;
        } else if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack extracted = extractStack(pouch, reg);
            if (!extracted.isEmpty()) {
                playRemoveOneSound(player);
                access.set(extracted);
            }
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        return false;
    }

    @Override
    public boolean overrideStackedOnOther(@NotNull ItemStack pouch, @NotNull Slot slot, @NotNull ClickAction action, @NotNull Player player) {
        if (pouch.getCount() != 1) return false;
        HolderLookup.Provider reg = player.registryAccess();
        ItemStack slotItem = slot.getItem();
        if (action == ClickAction.PRIMARY && !slotItem.isEmpty()) {
            if (tryInsert(pouch, slotItem, reg)) {
                playInsertSound(player);
            } else {
                playInsertFailSound(player);
            }
            broadcastChangesOnContainerMenu(player);
            return true;
        } else if (action == ClickAction.SECONDARY && slotItem.isEmpty()) {
            ItemStack extracted = extractStack(pouch, reg);
            if (!extracted.isEmpty()) {
                ItemStack leftover = slot.safeInsert(extracted);
                if (!leftover.isEmpty()) {
                    tryInsert(pouch, leftover, reg);
                } else {
                    playRemoveOneSound(player);
                }
            }
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        return false;
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return getTotalCount(stack) > 0;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return (int) (getTotalCount(stack) / (float) MAX_ITEMS * 13.0F);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return getTotalCount(stack) >= MAX_ITEMS ? FULL_BAR_COLOR : BAR_COLOR;
    }

    private static void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playInsertFailSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.4F, 0.5F);
    }

    private static void playDropContentsSound(Level level, Entity entity) {
        level.playSound(null, entity.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void broadcastChangesOnContainerMenu(Player player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != null) {
            menu.slotsChanged(player.getInventory());
        }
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
