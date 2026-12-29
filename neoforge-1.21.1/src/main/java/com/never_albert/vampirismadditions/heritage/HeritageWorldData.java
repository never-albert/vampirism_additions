package com.never_albert.vampirismadditions.heritage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-wide heritage store (backport of Vampirism 2.0 HeritageWorldData for NeoForge 1.21.1).
 * Keeps full player conversion trees and chronological heritage history even when players are offline.
 */
public final class HeritageWorldData extends SavedData {
    private static final String DATA_NAME = "vampirism_additions_heritage";
    private final MinecraftServer server;
    private final Map<UUID, HeritageRecord> records = new HashMap<>();
    private final Map<UUID, PlayerHeritage> playerHeritages = new HashMap<>();

    public HeritageWorldData(MinecraftServer server) {
        this.server = server;
    }

    public static @NotNull HeritageWorldData getData(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                () -> new HeritageWorldData(server),
                (tag, registries) -> load(server, tag)
            ),
            DATA_NAME
        );
    }

    public static UUID idForNamedNpc(String namedNpc) {
        return UUID.nameUUIDFromBytes(("vampirism:heritage:named:" + namedNpc).getBytes(StandardCharsets.UTF_8));
    }

    public static HeritageMembership membershipForNamedNpc(String namedNpc) {
        return new HeritageMembership(idForNamedNpc(namedNpc), HeritageOrigin.INHERITED, null, namedNpc, null);
    }

    public Map<UUID, HeritageMember> getMembers(UUID heritageId) {
        HeritageRecord record = this.records.get(heritageId);
        return record == null ? Map.of() : Collections.unmodifiableMap(record.members);
    }

    public List<HeritageHistory> getHeritagesForPlayer(UUID playerId) {
        return this.records.entrySet().stream()
            .flatMap(entry -> Optional.ofNullable(entry.getValue().members.get(playerId))
                .stream()
                .map(member -> new HeritageHistory(entry.getKey(), entry.getValue().namedNpc, member)))
            .toList();
    }

    public Optional<UUID> findPlayerByName(String name) {
        return this.records.values().stream()
            .flatMap(record -> record.members.values().stream())
            .filter(member -> member.playerName().equalsIgnoreCase(name))
            .map(HeritageMember::playerId)
            .findFirst();
    }

    public Optional<HeritageMembership> findNamedNpcMembership(String name) {
        return this.records.entrySet().stream()
            .filter(entry -> entry.getValue().namedNpc != null && entry.getValue().namedNpc.equalsIgnoreCase(name))
            .map(entry -> new HeritageMembership(entry.getKey(), HeritageOrigin.INHERITED, null, entry.getValue().namedNpc, null))
            .findFirst();
    }

    public Optional<HeritageMembership> getMembership(UUID playerId) {
        PlayerHeritage ph = this.playerHeritages.get(playerId);
        return ph == null ? Optional.empty() : Optional.ofNullable(ph.membership);
    }

    public Optional<HeritageMembership> getPendingMembership(UUID playerId) {
        PlayerHeritage ph = this.playerHeritages.get(playerId);
        return ph == null ? Optional.empty() : Optional.ofNullable(ph.pending);
    }

    void prepare(UUID playerId, HeritageMembership pending) {
        PlayerHeritage ph = this.playerHeritages.computeIfAbsent(playerId, k -> new PlayerHeritage());
        if (ph.membership != null) return;
        ph.pending = pending;
        ph.completingPendingTransition = false;
        setDirty();
    }

    void beginPendingTransition(UUID playerId) {
        PlayerHeritage ph = this.playerHeritages.get(playerId);
        if (ph != null) {
            ph.completingPendingTransition = ph.pending != null;
        }
    }

    void cancelPendingTransition(UUID playerId) {
        PlayerHeritage ph = this.playerHeritages.get(playerId);
        if (ph == null || (ph.pending == null && !ph.completingPendingTransition)) return;
        ph.pending = null;
        ph.completingPendingTransition = false;
        removeIfEmpty(playerId, ph);
        setDirty();
    }

    void ensureIndependentMembership(ServerPlayer player) {
        PlayerHeritage ph = this.playerHeritages.computeIfAbsent(player.getUUID(), k -> new PlayerHeritage());
        if (ph.membership == null) {
            ph.membership = independentMembership();
        }
        record(player, ph.membership);
    }

    void completeVampireTransition(ServerPlayer player) {
        PlayerHeritage ph = this.playerHeritages.computeIfAbsent(player.getUUID(), k -> new PlayerHeritage());
        if (ph.membership == null) {
            ph.membership = (ph.completingPendingTransition && ph.pending != null)
                ? ph.pending
                : (ph.pending != null ? ph.pending : independentMembership());
        }
        ph.pending = null;
        ph.completingPendingTransition = false;
        record(player, ph.membership);
    }

    void runAwayFromHeritage(ServerPlayer player) {
        PlayerHeritage ph = this.playerHeritages.computeIfAbsent(player.getUUID(), k -> new PlayerHeritage());
        ph.membership = independentMembership();
        ph.pending = null;
        ph.completingPendingTransition = false;
        record(player, ph.membership);
    }

    void leaveHeritage(UUID playerId) {
        PlayerHeritage ph = this.playerHeritages.get(playerId);
        if (ph == null) return;
        ph.membership = null;
        ph.pending = null;
        ph.completingPendingTransition = false;
        removeIfEmpty(playerId, ph);
        setDirty();
    }

    void record(ServerPlayer player, HeritageMembership membership) {
        UUID playerId = player.getUUID();
        HeritageRecord record = this.records.computeIfAbsent(membership.heritageId(), k -> new HeritageRecord(membership.namedNpc()));
        record.members.put(playerId, new HeritageMember(
            playerId,
            player.getGameProfile().getName(),
            membership.parentPlayerId(),
            membership.parentNpcId(),
            membership.origin(),
            this.server.overworld().getGameTime()
        ));
        setDirty();
    }

    void updatePlayerName(ServerPlayer player) {
        String name = player.getGameProfile().getName();
        boolean changed = false;
        for (HeritageRecord record : this.records.values()) {
            HeritageMember m = record.members.get(player.getUUID());
            if (m != null && !m.playerName().equals(name)) {
                record.members.put(m.playerId(), new HeritageMember(m.playerId(), name, m.parentPlayerId(), m.parentNpcId(), m.origin(), m.recordedAt()));
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    private static HeritageMembership independentMembership() {
        return new HeritageMembership(UUID.randomUUID(), HeritageOrigin.INDEPENDENT, null, null, null);
    }

    private void removeIfEmpty(UUID playerId, PlayerHeritage ph) {
        if (ph.membership == null && ph.pending == null) {
            this.playerHeritages.remove(playerId);
        }
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        ListTag recordsList = new ListTag();
        this.records.forEach((id, record) -> {
            CompoundTag recTag = new CompoundTag();
            recTag.putUUID("id", id);
            if (record.namedNpc != null) recTag.putString("named_npc", record.namedNpc);
            ListTag membersList = new ListTag();
            record.members.forEach((pid, m) -> {
                CompoundTag mt = new CompoundTag();
                mt.putUUID("id", pid);
                mt.putString("name", m.playerName());
                if (m.parentPlayerId() != null) mt.putUUID("parent", m.parentPlayerId());
                if (m.parentNpcId() != null) mt.putString("parent_npc", m.parentNpcId());
                mt.putString("origin", m.origin().name());
                mt.putLong("recorded", m.recordedAt());
                membersList.add(mt);
            });
            recTag.put("members", membersList);
            recordsList.add(recTag);
        });
        tag.put("records", recordsList);

        ListTag playersList = new ListTag();
        this.playerHeritages.forEach((id, ph) -> {
            if (ph.membership == null && ph.pending == null) return;
            CompoundTag pt = new CompoundTag();
            pt.putUUID("id", id);
            if (ph.membership != null) pt.put("membership", writeMembership(ph.membership));
            if (ph.pending != null) pt.put("pending", writeMembership(ph.pending));
            playersList.add(pt);
        });
        tag.put("players", playersList);
        return tag;
    }

    private static HeritageWorldData load(MinecraftServer server, CompoundTag tag) {
        HeritageWorldData data = new HeritageWorldData(server);
        ListTag recordsList = tag.getList("records", Tag.TAG_COMPOUND);
        for (int i = 0; i < recordsList.size(); i++) {
            CompoundTag recTag = recordsList.getCompound(i);
            if (!recTag.hasUUID("id")) continue;
            UUID id = recTag.getUUID("id");
            String namedNpc = recTag.contains("named_npc", Tag.TAG_STRING) ? recTag.getString("named_npc") : null;
            HeritageRecord rec = new HeritageRecord(namedNpc);
            ListTag membersList = recTag.getList("members", Tag.TAG_COMPOUND);
            for (int j = 0; j < membersList.size(); j++) {
                CompoundTag mt = membersList.getCompound(j);
                if (!mt.hasUUID("id")) continue;
                UUID pid = mt.getUUID("id");
                String name = mt.getString("name");
                UUID parent = mt.hasUUID("parent") ? mt.getUUID("parent") : null;
                String parentNpc = mt.contains("parent_npc", Tag.TAG_STRING) ? mt.getString("parent_npc") : null;
                HeritageOrigin origin = HeritageOrigin.byName(mt.getString("origin"));
                long recorded = mt.getLong("recorded");
                rec.members.put(pid, new HeritageMember(pid, name, parent, parentNpc, origin, recorded));
            }
            data.records.put(id, rec);
        }
        ListTag playersList = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < playersList.size(); i++) {
            CompoundTag pt = playersList.getCompound(i);
            if (!pt.hasUUID("id")) continue;
            UUID pid = pt.getUUID("id");
            PlayerHeritage ph = new PlayerHeritage();
            if (pt.contains("membership", Tag.TAG_COMPOUND)) ph.membership = readMembership(pt.getCompound("membership"));
            if (pt.contains("pending", Tag.TAG_COMPOUND)) ph.pending = readMembership(pt.getCompound("pending"));
            if (ph.membership != null || ph.pending != null) {
                data.playerHeritages.put(pid, ph);
            }
        }
        return data;
    }

    private static CompoundTag writeMembership(HeritageMembership m) {
        CompoundTag t = new CompoundTag();
        t.putUUID("id", m.heritageId());
        t.putString("origin", m.origin().name());
        if (m.parentPlayerId() != null) t.putUUID("parent", m.parentPlayerId());
        if (m.namedNpc() != null) t.putString("named_npc", m.namedNpc());
        if (m.parentNpcId() != null) t.putString("parent_npc", m.parentNpcId());
        return t;
    }

    private static @Nullable HeritageMembership readMembership(CompoundTag t) {
        if (!t.hasUUID("id")) return null;
        return new HeritageMembership(
            t.getUUID("id"),
            HeritageOrigin.byName(t.getString("origin")),
            t.hasUUID("parent") ? t.getUUID("parent") : null,
            t.contains("named_npc", Tag.TAG_STRING) ? t.getString("named_npc") : null,
            t.contains("parent_npc", Tag.TAG_STRING) ? t.getString("parent_npc") : null
        );
    }

    public record HeritageMember(UUID playerId, String playerName, @Nullable UUID parentPlayerId, @Nullable String parentNpcId, HeritageOrigin origin, long recordedAt) {}

    public record HeritageHistory(UUID heritageId, @Nullable String namedNpc, HeritageMember member) {
        public HeritageMembership membership() {
            return new HeritageMembership(this.heritageId, this.member.origin(), this.member.parentPlayerId(), this.namedNpc, this.member.parentNpcId());
        }
    }

    private static final class PlayerHeritage {
        private @Nullable HeritageMembership membership;
        private @Nullable HeritageMembership pending;
        private boolean completingPendingTransition;
    }

    private static final class HeritageRecord {
        private final @Nullable String namedNpc;
        private final Map<UUID, HeritageMember> members = new HashMap<>();

        private HeritageRecord(@Nullable String namedNpc) {
            this.namedNpc = namedNpc;
        }
    }
}
