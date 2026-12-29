package com.never_albert.vampirismadditions.heritage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.never_albert.vampirismadditions.VampirismAdditions;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Loads predefined supporter/lore heritage trees from vampirism_additions_heritages.json
 * (backported from Vampirism 2.0 heritages.json).
 */
public final class PredefinedHeritages {
    private static boolean loaded = false;
    private static final Map<String, PredefinedHeritage> BY_ID = new HashMap<>();
    private static final Map<String, PredefinedHeritage> BY_MEMBER_ID = new HashMap<>();
    private static final Map<String, PredefinedHeritage> BY_NAME_LOWER = new HashMap<>();

    private PredefinedHeritages() {}

    public static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try (InputStream is = PredefinedHeritages.class.getResourceAsStream("/vampirism_additions_heritages.json")) {
            if (is == null) return;
            JsonArray arr = JsonParser.parseReader(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement elem : arr) {
                if (!elem.isJsonObject()) continue;
                JsonObject obj = elem.getAsJsonObject();
                String id = obj.get("id").getAsString();
                HeritageName treeName = obj.has("name") && !obj.get("name").isJsonNull()
                    ? HeritageName.parse(obj.get("name").getAsString())
                    : null;
                List<StaticMemberDef> members = new ArrayList<>();
                for (JsonElement mEl : obj.getAsJsonArray("members")) {
                    JsonObject mo = mEl.getAsJsonObject();
                    String mid = mo.get("id").getAsString();
                    boolean lostHistory = mo.has("lost_history") && mo.get("lost_history").getAsBoolean();
                    HeritageName mName;
                    if (mo.has("name") && !mo.get("name").isJsonNull()) {
                        mName = HeritageName.parse(mo.get("name").getAsString());
                    } else if (lostHistory && !mo.has("parent")) {
                        mName = HeritageName.EMPTY;
                    } else {
                        // Supporter NPC entry: display id as supporter name
                        mName = HeritageName.literal(mid);
                    }
                    String parent = mo.has("parent") && !mo.get("parent").isJsonNull() ? mo.get("parent").getAsString() : null;
                    String face = mo.has("face") && !mo.get("face").isJsonNull() ? mo.get("face").getAsString() : null;
                    members.add(new StaticMemberDef(mid, mName, parent, lostHistory, face));
                }
                PredefinedHeritage h = new PredefinedHeritage(id, treeName, List.copyOf(members));
                BY_ID.put(id.toLowerCase(Locale.ROOT), h);
                if (treeName != null && !treeName.plain().isBlank()) {
                    BY_NAME_LOWER.put(treeName.plain().toLowerCase(Locale.ROOT), h);
                }
                for (StaticMemberDef m : members) {
                    BY_MEMBER_ID.put(m.id().toLowerCase(Locale.ROOT), h);
                    if (!m.name().isEmpty()) {
                        BY_NAME_LOWER.putIfAbsent(m.name().plain().toLowerCase(Locale.ROOT), h);
                    }
                }
            }
        } catch (Exception e) {
            VampirismAdditions.LOGGER.warn("Failed to load predefined heritages: {}", e.getMessage());
        }
    }

    public static Optional<PredefinedHeritage> getById(String id) {
        if (id == null) return Optional.empty();
        ensureLoaded();
        return Optional.ofNullable(BY_ID.get(id.toLowerCase(Locale.ROOT)));
    }

    public static Optional<PredefinedHeritage> getBySupporterOrMember(String nameOrId) {
        if (nameOrId == null || nameOrId.isBlank()) return Optional.empty();
        ensureLoaded();
        String key = nameOrId.trim().toLowerCase(Locale.ROOT);
        PredefinedHeritage h = BY_MEMBER_ID.get(key);
        if (h == null) h = BY_ID.get(key);
        if (h == null) h = BY_NAME_LOWER.get(key);
        return Optional.ofNullable(h);
    }

    public record PredefinedHeritage(String id, @Nullable HeritageName name, List<StaticMemberDef> members) {}

    public record StaticMemberDef(String id, HeritageName name, @Nullable String parentId, boolean lostHistory, @Nullable String face) {}
}
