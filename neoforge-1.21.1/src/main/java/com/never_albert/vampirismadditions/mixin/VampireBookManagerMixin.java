package com.never_albert.vampirismadditions.mixin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.util.VampireBookManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Injects all 20 Vampirism 2.0 lore books into VampireBookManager (NeoForge 1.21.1),
 * with dynamic RU/EN localization on the client.
 */
@Mixin(value = VampireBookManager.class, remap = false)
public abstract class VampireBookManagerMixin {
    @Shadow @Final
    private Map<String, VampireBookManager.BookContext> idToBook;

    @Shadow @Final
    private List<VampireBookManager.BookContext> nonUnique;

    @Unique
    private static final Map<String, VampireBookManager.BookInfo> VA_BOOKS_RU = new HashMap<>();

    @Unique
    private static final Map<String, VampireBookManager.BookInfo> VA_BOOKS_EN = new HashMap<>();

    @Inject(method = "init()V", at = @At("TAIL"))
    private void vampirismAdditions$register20DevBooks(CallbackInfo ci) {
        VA_BOOKS_RU.clear();
        VA_BOOKS_EN.clear();
        try (InputStream stream = VampireBookManagerMixin.class.getResourceAsStream("/assets/vampirism_additions/vampire_books_20.json")) {
            if (stream == null) return;
            JsonArray array = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement elem : array) {
                JsonObject obj = elem.getAsJsonObject();
                String id = obj.get("id").getAsString();
                String titleEn = obj.get("title_en").getAsString();
                String titleRu = obj.get("title_ru").getAsString();
                String authorEn = obj.get("author_en").getAsString();
                String authorRu = obj.get("author_ru").getAsString();
                List<String> contentsEn = readPages(obj.getAsJsonArray("contents_en"));
                List<String> contentsRu = readPages(obj.getAsJsonArray("contents_ru"));

                VampireBookManager.BookInfo infoEn = new VampireBookManager.BookInfo(titleEn, authorEn, contentsEn);
                VampireBookManager.BookInfo infoRu = new VampireBookManager.BookInfo(titleRu, authorRu, contentsRu);
                VA_BOOKS_EN.put(id, infoEn);
                VA_BOOKS_RU.put(id, infoRu);

                boolean preferRu = isClientRussian();
                VampireBookManager.BookInfo chosen = preferRu ? infoRu : infoEn;
                VampireBookManager.BookContext ctx = new VampireBookManager.BookContext(chosen, id, false, "vampirism_additions");
                this.idToBook.put(id, ctx);
                this.nonUnique.add(ctx);
            }
            VampirismAdditions.LOGGER.info("Loaded {} Vampirism 2.0 lore books into VampireBookManager", VA_BOOKS_EN.size());
        } catch (Exception e) {
            VampirismAdditions.LOGGER.error("Failed to load 20 Vampirism 2.0 lore books", e);
        }
    }

    @Inject(method = "getBookById(Ljava/lang/String;)Lde/teamlapen/vampirism/util/VampireBookManager$BookInfo;", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$localizeBookInfo(String id, CallbackInfoReturnable<VampireBookManager.BookInfo> cir) {
        if (id != null && VA_BOOKS_EN.containsKey(id)) {
            cir.setReturnValue(isClientRussian() ? VA_BOOKS_RU.get(id) : VA_BOOKS_EN.get(id));
        }
    }

    @Unique
    private static List<String> readPages(JsonArray arr) {
        List<String> pages = new ArrayList<>();
        if (arr == null) return pages;
        for (JsonElement el : arr) {
            pages.add(el.getAsString());
        }
        return pages;
    }

    @Unique
    private static boolean isClientRussian() {
        if (FMLEnvironment.dist != Dist.CLIENT) return false;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null) {
                String code = mc.getLanguageManager().getSelected();
                return code != null && code.startsWith("ru");
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
