package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.heritage.HeritageLibrary;
import com.never_albert.vampirismadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Full backport of Vampirism 2.0 Heritage Book (NeoForge 1.21.1).
 * Rename on an Anvil to any player or named vampire, place on a Lectern surrounded by bookshelves
 * (power >= 15) to research over one Minecraft day, then right-click (or read on lectern) to view
 * the interactive Heritage tree screen.
 */
public class HeritageBookItem extends Item {
    private static final String TAG_SUBJECT = "HeritageSubject";
    private static final String TAG_PROGRESS = "HeritageProgress";
    private static final String TAG_RESEARCHER = "HeritageResearcher";

    public HeritageBookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static @Nullable String getTargetName(ItemStack stack) {
        if (!stack.is(ModItems.HERITAGE_BOOK.get())) return null;
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName == null || customName.getString().isBlank()) return null;
        return customName.getString();
    }

    private static @Nullable CompoundTag getMatchingResearchTag(ItemStack stack) {
        String target = getTargetName(stack);
        if (target == null) return null;
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        CompoundTag tag = cd.copyTag();
        if (!target.equals(tag.getString(TAG_SUBJECT))) return null;
        return tag;
    }

    public static int getResearchProgress(ItemStack stack) {
        CompoundTag tag = getMatchingResearchTag(stack);
        return tag == null ? 0 : Math.max(0, tag.getInt(TAG_PROGRESS));
    }

    public static boolean isResearched(ItemStack stack) {
        return getResearchProgress(stack) >= HeritageLibrary.RESEARCH_DURATION;
    }

    public static Optional<UUID> getResearcher(ItemStack stack) {
        CompoundTag tag = getMatchingResearchTag(stack);
        if (tag != null && tag.hasUUID(TAG_RESEARCHER)) {
            return Optional.of(tag.getUUID(TAG_RESEARCHER));
        }
        return Optional.empty();
    }

    public static void setResearch(ItemStack stack, int progress, Optional<UUID> researcher) {
        String target = getTargetName(stack);
        if (target == null) return;
        Optional<UUID> effectiveResearcher = researcher.or(() -> getResearcher(stack));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(TAG_SUBJECT, target);
            tag.putInt(TAG_PROGRESS, Math.max(0, Math.min(HeritageLibrary.RESEARCH_DURATION, progress)));
            effectiveResearcher.ifPresent(uuid -> tag.putUUID(TAG_RESEARCHER, uuid));
        });
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String targetName = getTargetName(stack);
        if (targetName == null) {
            if (level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.vampirism_additions.heritage_book.needs_name"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide()) {
            com.never_albert.vampirismadditions.client.gui.heritage.HeritageClientHooks.openBookScreen(targetName);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return isResearched(stack) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (getTargetName(stack) == null) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heritage_book").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }
        int progress = getResearchProgress(stack);
        String status = progress >= HeritageLibrary.RESEARCH_DURATION ? "researched" : progress > 0 ? "researching" : "blank";
        tooltip.add(Component.translatable("tooltip.vampirism_additions.heritage_book." + status).withStyle(ChatFormatting.GRAY));
        if (progress > 0 && progress < HeritageLibrary.RESEARCH_DURATION) {
            int pct = (int) (progress * 100L / HeritageLibrary.RESEARCH_DURATION);
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heritage_book.progress", pct).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
