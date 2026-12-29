package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.compat.BloodlinesCompat;
import com.never_albert.vampirismadditions.compat.VampiricAgeingCompat;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Backport of Vampirism 2.0 Heritage Book (NeoForge 1.21.1).
 * Rename on an Anvil to any player's name (or Shift+RMB to bind to yourself), then right-click
 * to research and display their complete vampiric/faction heritage dossier.
 */
public class HeritageBookItem extends Item {
    private static final String TAG_SUBJECT = "HeritageSubject";
    private static final String TAG_FACTION = "HeritageFaction";
    private static final String TAG_LEVEL = "HeritageLevel";
    private static final String TAG_LORD = "HeritageLord";
    private static final String TAG_BLOODLINE = "HeritageBloodline";
    private static final String TAG_AGE = "HeritageAge";

    public HeritageBookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    private static boolean isResearched(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd != null && cd.copyTag().contains(TAG_SUBJECT);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return isResearched(stack) || super.isFoil(stack);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        String targetName;
        if (player.isShiftKeyDown() || customName == null || customName.getString().isBlank()) {
            targetName = serverPlayer.getGameProfile().getName();
            if (customName == null || customName.getString().isBlank()) {
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(targetName));
            }
        } else {
            targetName = customName.getString().trim();
        }

        ServerPlayer subject = serverPlayer.server.getPlayerList().getPlayerByName(targetName);
        if (subject != null) {
            CompoundTag snap = captureSnapshot(subject);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.merge(snap));
            sendDossier(serverPlayer, snap);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null && targetName.equalsIgnoreCase(cd.copyTag().getString(TAG_SUBJECT))) {
            sendDossier(serverPlayer, cd.copyTag());
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        serverPlayer.displayClientMessage(
            Component.translatable("message.vampirism_additions.heritage_book.not_found", targetName)
                .withStyle(ChatFormatting.RED),
            true
        );
        return InteractionResultHolder.fail(stack);
    }

    private static CompoundTag captureSnapshot(ServerPlayer subject) {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_SUBJECT, subject.getGameProfile().getName());
        var handlerOpt = FactionPlayerHandler.getOpt(subject);
        if (handlerOpt.isPresent()) {
            var h = handlerOpt.get();
            var fac = h.getCurrentFaction();
            String facKey = fac == VReference.VAMPIRE_FACTION ? "vampire"
                : fac == VReference.HUNTER_FACTION ? "hunter" : "human";
            tag.putString(TAG_FACTION, facKey);
            tag.putInt(TAG_LEVEL, h.getCurrentLevel());
            var kd = ModAttachments.getKingData(subject);
            if (kd.isKing()) {
                tag.putString(TAG_LORD, h.titleGender() == IPlayableFaction.TitleGender.FEMALE ? "queen" : "king");
            } else if (kd.isMarshall()) {
                tag.putString(TAG_LORD, "marshall");
            } else if (h.getLordLevel() > 0) {
                tag.putString(TAG_LORD, "lord_" + h.getLordLevel());
            } else {
                tag.putString(TAG_LORD, "none");
            }
        } else {
            tag.putString(TAG_FACTION, "human");
            tag.putInt(TAG_LEVEL, 0);
            tag.putString(TAG_LORD, "none");
        }
        CompoundTag bl = new CompoundTag();
        BloodlinesCompat.saveBloodline(subject, bl);
        if (bl.contains(BloodlinesCompat.TAG_BLOODLINE_ID)) {
            tag.putString(TAG_BLOODLINE, bl.getString(BloodlinesCompat.TAG_BLOODLINE_ID));
            tag.putInt(TAG_BLOODLINE + "Rank", bl.getInt(BloodlinesCompat.TAG_BLOODLINE_RANK));
        }
        CompoundTag age = new CompoundTag();
        VampiricAgeingCompat.saveAge(subject, age);
        if (age.getInt(VampiricAgeingCompat.TAG_AGE_RANK) > 0) {
            tag.putInt(TAG_AGE, age.getInt(VampiricAgeingCompat.TAG_AGE_RANK));
        }
        return tag;
    }

    private static void sendDossier(ServerPlayer viewer, CompoundTag data) {
        viewer.sendSystemMessage(Component.translatable("message.vampirism_additions.heritage_book.header", data.getString(TAG_SUBJECT))
            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        viewer.sendSystemMessage(Component.translatable("message.vampirism_additions.heritage_book.faction",
            Component.translatable("text.vampirism_additions.faction." + data.getString(TAG_FACTION)),
            data.getInt(TAG_LEVEL)).withStyle(ChatFormatting.GRAY));
        String lord = data.getString(TAG_LORD);
        if (!lord.isEmpty() && !"none".equals(lord)) {
            Component rankComp;
            if ("king".equals(lord)) {
                rankComp = Component.translatable("text.vampirism_additions.lord_title.vampire.male.king");
            } else if ("queen".equals(lord)) {
                rankComp = Component.translatable("text.vampirism_additions.lord_title.vampire.female.king");
            } else if ("marshall".equals(lord)) {
                rankComp = Component.translatable("text.vampirism_additions.lord_title.hunter.marshall");
            } else if (lord.startsWith("lord_")) {
                rankComp = Component.translatable("text.vampirism_additions.heritage_rank.lord", lord.substring(5));
            } else {
                rankComp = Component.literal(lord);
            }
            viewer.sendSystemMessage(Component.translatable("message.vampirism_additions.heritage_book.rank", rankComp)
                .withStyle(ChatFormatting.GOLD));
        }
        if (data.contains(TAG_BLOODLINE)) {
            String blId = data.getString(TAG_BLOODLINE);
            String blPath = blId.contains(":") ? blId.substring(blId.indexOf(':') + 1) : blId;
            int blRank = Math.max(1, data.getInt(TAG_BLOODLINE + "Rank"));
            Component blName = Component.translatableWithFallback("bloodlines.bloodline." + blPath, blPath);
            Component blFormatted = Component.translatable("tooltip.vampirism_additions.power_injection.bloodline", blName, blRank);
            viewer.sendSystemMessage(Component.translatable("message.vampirism_additions.heritage_book.bloodline", blFormatted)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (data.getInt(TAG_AGE) > 0) {
            viewer.sendSystemMessage(Component.translatable("message.vampirism_additions.heritage_book.age", data.getInt(TAG_AGE))
                .withStyle(ChatFormatting.AQUA));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd != null && cd.copyTag().contains(TAG_SUBJECT)) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heritage_book.researched", cd.copyTag().getString(TAG_SUBJECT))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.heritage_book.hint")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
