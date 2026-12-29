package com.never_albert.vampirismadditions.heritage;

import com.never_albert.vampirismadditions.item.HeritageBookItem;
import com.never_albert.vampirismadditions.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-side handler for building and sending Heritage tree snapshots to clients.
 */
public final class HeritagePacketHandler {
    private HeritagePacketHandler() {}

    public static void handleRequestHeritage(ServerPlayer player, @Nullable UUID requestedHeritageId, @Nullable String targetName, @Nullable BlockPos lecternPos) {
        HeritageWorldData heritageData = HeritageWorldData.getData(player.server);
        if (lecternPos != null || targetName != null) {
            ItemStack book = lecternPos != null
                ? HeritageLectern.getReadableLectern(player, lecternPos).map(LecternBlockEntity::getBook).orElse(ItemStack.EMPTY)
                : findHeldHeritageBook(player, targetName);
            String bookName = HeritageBookItem.getTargetName(book);
            if (bookName == null) {
                sendUnavailable(player, List.of(), null);
                return;
            }
            if (!HeritageBookItem.isResearched(book)) {
                String notice = HeritageBookItem.getResearchProgress(book) > 0
                    ? "gui.vampirism_additions.heritage.researching"
                    : "gui.vampirism_additions.heritage.blank";
                sendUnavailable(player, List.of(), Component.translatable(notice));
                return;
            }
            if (HeritageBookItem.getResearcher(book).filter(player.getUUID()::equals).isPresent()) {
                HeritageLibrary.awardResearchedAdvancement(player);
            }

            Optional<UUID> namedPlayer = heritageData.findPlayerByName(bookName);
            if (namedPlayer.isPresent()) {
                sendPlayerHeritages(player, heritageData, namedPlayer.get(), requestedHeritageId);
            } else {
                findNpcMembership(heritageData, bookName).ifPresentOrElse(
                    membership -> sendTree(player, heritageData, membership, List.of(membership.heritageId()), true),
                    () -> sendUnavailable(player, List.of(), null)
                );
            }
            return;
        }

        // Opening own heritage from Vampirism menu: ensure vampire is recorded
        if (de.teamlapen.vampirism.util.Helper.isVampire(player)) {
            HeritageManager.ensureVampireRecorded(player);
        }
        sendPlayerHeritages(player, heritageData, player.getUUID(), requestedHeritageId);
    }

    private static void sendPlayerHeritages(ServerPlayer receiver, HeritageWorldData heritageData, UUID playerId, @Nullable UUID requestedHeritageId) {
        List<HeritageWorldData.HeritageHistory> history = heritageData.getHeritagesForPlayer(playerId);
        Optional<HeritageMembership> current = heritageData.getMembership(playerId);
        UUID currentId = current.map(HeritageMembership::heritageId).orElse(null);

        List<UUID> heritageIds = new ArrayList<>(history.stream()
            .filter(h -> !h.heritageId().equals(currentId))
            .sorted(Comparator.comparingLong((HeritageWorldData.HeritageHistory h) -> h.member().recordedAt())
                .thenComparing(HeritageWorldData.HeritageHistory::heritageId))
            .map(HeritageWorldData.HeritageHistory::heritageId)
            .toList());
        if (currentId != null) {
            heritageIds.add(currentId);
        }

        UUID selectedId = requestedHeritageId != null ? requestedHeritageId : (heritageIds.isEmpty() ? null : heritageIds.getLast());
        Optional<HeritageMembership> selected = current.filter(m -> m.heritageId().equals(selectedId))
            .or(() -> history.stream()
                .filter(h -> h.heritageId().equals(selectedId))
                .map(HeritageWorldData.HeritageHistory::membership)
                .findFirst());
        selected.ifPresentOrElse(
            membership -> sendTree(receiver, heritageData, membership, heritageIds,
                current.map(cm -> cm.heritageId().equals(membership.heritageId())).orElse(false)),
            () -> sendUnavailable(receiver, heritageIds, null)
        );
    }

    private static ItemStack findHeldHeritageBook(ServerPlayer player, String targetName) {
        for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            if (targetName.equals(HeritageBookItem.getTargetName(stack))) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static Optional<HeritageMembership> findNpcMembership(HeritageWorldData heritageData, String targetName) {
        return heritageData.findNamedNpcMembership(targetName)
            .or(() -> PredefinedHeritages.getBySupporterOrMember(targetName)
                .map(h -> HeritageWorldData.membershipForNamedNpc(h.id())));
    }

    private static void sendUnavailable(ServerPlayer player, List<UUID> heritageIds, @Nullable Component notice) {
        ModNetwork.sendHeritageData(player, new ModNetwork.HeritageDataPacket(
            Optional.empty(), Optional.empty(), List.of(), List.of(), Optional.empty(), heritageIds, true, Optional.ofNullable(notice)
        ));
    }

    private static void sendTree(ServerPlayer player, HeritageWorldData heritageData, HeritageMembership membership, List<UUID> heritageIds, boolean currentHeritage) {
        String namedNpc = membership.namedNpc();
        Optional<PredefinedHeritages.PredefinedHeritage> predefined = namedNpc == null
            ? Optional.empty()
            : PredefinedHeritages.getById(namedNpc);

        List<ModNetwork.HeritagePlayerMember> members = heritageData.getMembers(membership.heritageId()).values().stream()
            .map(m -> {
                String parentNpcId = m.parentNpcId();
                if (parentNpcId == null && m.parentPlayerId() == null && namedNpc != null && predefined.isPresent()
                    && predefined.get().members().stream().anyMatch(sm -> sm.id().equalsIgnoreCase(namedNpc))) {
                    parentNpcId = namedNpc;
                }
                return new ModNetwork.HeritagePlayerMember(m.playerId(), m.playerName(), Optional.ofNullable(m.parentPlayerId()), Optional.ofNullable(parentNpcId));
            })
            .toList();

        List<ModNetwork.HeritageStaticMember> staticMembers = predefined.stream()
            .flatMap(h -> h.members().stream())
            .map(sm -> new ModNetwork.HeritageStaticMember(sm.id(), sm.name(), Optional.ofNullable(sm.parentId()), sm.lostHistory(), Optional.ofNullable(sm.face())))
            .toList();

        String founderName = predefined.isPresent() ? null : namedNpc;
        ModNetwork.sendHeritageData(player, new ModNetwork.HeritageDataPacket(
            Optional.ofNullable(founderName),
            predefined.map(PredefinedHeritages.PredefinedHeritage::name),
            staticMembers,
            members,
            Optional.of(membership.heritageId()),
            heritageIds,
            currentHeritage,
            Optional.empty()
        ));
    }
}
