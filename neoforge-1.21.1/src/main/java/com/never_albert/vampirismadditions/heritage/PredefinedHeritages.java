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
 * (1:1 backport of Vampirism 2.0 heritages.json + supporter display names and skin profiles).
 */
public final class PredefinedHeritages {
    private static boolean loaded = false;
    private static final Map<String, PredefinedHeritage> BY_ID = new HashMap<>();
    private static final Map<String, PredefinedHeritage> BY_MEMBER_ID = new HashMap<>();
    private static final Map<String, PredefinedHeritage> BY_NAME_LOWER = new HashMap<>();

    private record SupporterInfo(String id, String displayName, String skinProfile) {}

    // Official Vampirism 2.0 vampire supporters referenced in heritages.json
    private static final List<SupporterInfo> SUPPORTERS = List.of(
        new SupporterInfo("lunofe", "Lunavae Morvaine", "lunofe"),
        new SupporterInfo("s_olace", "Sinister Solace", "S_olace"),
        new SupporterInfo("special_krab", "The nightmarish Krab", "God_Seth_Big"),
        new SupporterInfo("volqonah", "Valorous Vol", "Volqonah"),
        new SupporterInfo("supermike", "Merciless Mike", "supermike1999"),
        new SupporterInfo("cournbread", "Cultist Courn", "CournBread"),
        new SupporterInfo("mazdallier", "Mazdallier", "mazdallier"),
        new SupporterInfo("bronzeshadow", "Adrian DraxWind", "bronzeshadow"),
        new SupporterInfo("wildbill", "The powerful Bill", "wildbill"),
        new SupporterInfo("spade", "Marchioness Spade", "F_Spade")
    );
    private static final Map<String, SupporterInfo> SUPPORTER_BY_KEY = new HashMap<>();

    static {
        for (SupporterInfo info : SUPPORTERS) {
            SUPPORTER_BY_KEY.put(info.id().toLowerCase(Locale.ROOT), info);
            SUPPORTER_BY_KEY.put(info.displayName().toLowerCase(Locale.ROOT), info);
            SUPPORTER_BY_KEY.put(info.skinProfile().toLowerCase(Locale.ROOT), info);
        }
    }

    private PredefinedHeritages() {}

    public static @Nullable String resolveSupporterId(@Nullable String nameOrTexture) {
        if (nameOrTexture == null || nameOrTexture.isBlank()) return null;
        SupporterInfo info = SUPPORTER_BY_KEY.get(nameOrTexture.trim().toLowerCase(Locale.ROOT));
        return info == null ? null : info.id();
    }

    public static @Nullable String getSupporterSkinProfile(@Nullable String staticId) {
        if (staticId == null || staticId.isBlank()) return null;
        SupporterInfo info = SUPPORTER_BY_KEY.get(staticId.trim().toLowerCase(Locale.ROOT));
        return info == null ? null : info.skinProfile();
    }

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
                        SupporterInfo sup = SUPPORTER_BY_KEY.get(mid.toLowerCase(Locale.ROOT));
                        mName = HeritageName.literal(sup != null ? sup.displayName() : mid);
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
                    SupporterInfo sup = SUPPORTER_BY_KEY.get(m.id().toLowerCase(Locale.ROOT));
                    if (sup != null) {
                        BY_MEMBER_ID.put(sup.skinProfile().toLowerCase(Locale.ROOT), h);
                        BY_NAME_LOWER.put(sup.displayName().toLowerCase(Locale.ROOT), h);
                    }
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
