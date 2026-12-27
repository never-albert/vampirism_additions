package com.never_albert.vampirismadditions.client.gui.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Port of Vampirism 26.1.2 VampireFaceOverlay.
 * Reads opaque pixel bounds of eye/fang overlay textures on the 8x8 player face UV region.
 */
public final class VampireFaceOverlay {
    public static final int FACE_U = 8;
    public static final int FACE_V = 8;
    public static final int FACE_SIZE = 8;
    public static final int HALF = FACE_SIZE / 2;
    public static final int TEXTURE_SIZE = 64;

    private static final Map<ResourceLocation, Optional<Data>> CACHE = new HashMap<>();

    private VampireFaceOverlay() {}

    public record Box(int x, int y, int width, int height) {}

    public record Pair(Box left, Box right) {
        public int width() {
            return Math.max(left.width, right.width);
        }

        public int height() {
            return Math.max(left.height, right.height);
        }
    }

    public record Sprite(Box source, int x, int y) {}

    private record Data(@Nullable Box left, @Nullable Box right, Box all) {}

    @Nullable
    public static Pair eyes(ResourceLocation texture) {
        Data data = data(texture);
        if (data == null || data.left == null || data.right == null) return null;
        return new Pair(data.left, data.right);
    }

    @Nullable
    public static Box motif(ResourceLocation texture) {
        Data data = data(texture);
        return data == null ? null : data.all;
    }

    @Nullable
    public static List<Sprite> defaultSprites(ResourceLocation texture, boolean eyes) {
        if (eyes) {
            Pair pair = eyes(texture);
            if (pair == null) return null;
            return List.of(
                new Sprite(pair.left, pair.left.x, pair.left.y),
                new Sprite(pair.right, pair.right.x, pair.right.y)
            );
        }
        Box motif = motif(texture);
        return motif == null ? null : List.of(new Sprite(motif, motif.x, motif.y));
    }

    @Nullable
    public static List<Sprite> sprites(ResourceLocation texture, boolean eyes, int position) {
        int x = position % FACE_SIZE;
        int y = position / FACE_SIZE;
        if (eyes) {
            Pair pair = eyes(texture);
            if (pair == null) return null;
            x = clamp(x, HALF - pair.width());
            y = clamp(y, FACE_SIZE - pair.height());
            return List.of(
                new Sprite(pair.left, x, y),
                new Sprite(pair.right, FACE_SIZE - x - pair.right.width, y)
            );
        }
        Box motif = motif(texture);
        if (motif == null) return null;
        return List.of(new Sprite(motif, clamp(x, FACE_SIZE - motif.width), clamp(y, FACE_SIZE - motif.height)));
    }

    public static int positionAt(ResourceLocation texture, boolean eyes, int x, int y) {
        int width = 1;
        int height = 1;
        if (eyes) {
            Pair pair = eyes(texture);
            if (pair != null) {
                width = pair.width();
                height = pair.height();
            }
            if (x >= HALF) x = FACE_SIZE - x - width;
            x = clamp(x, HALF - width);
        } else {
            Box motif = motif(texture);
            if (motif != null) {
                width = motif.width;
                height = motif.height;
            }
            x = clamp(x, FACE_SIZE - width);
        }
        y = clamp(y, FACE_SIZE - height);
        return y * FACE_SIZE + x;
    }

    private static int clamp(int value, int max) {
        return Mth.clamp(value, 0, Math.max(0, max));
    }

    public static void clearCache() {
        CACHE.clear();
    }

    @Nullable
    private static Data data(ResourceLocation texture) {
        return CACHE.computeIfAbsent(texture, VampireFaceOverlay::read).orElse(null);
    }

    private static Optional<Data> read(ResourceLocation texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) return Optional.empty();
        try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            int imgW = image.getWidth();
            int imgH = image.getHeight();
            int scaleX = Math.max(1, imgW / TEXTURE_SIZE);
            int scaleY = Math.max(1, imgH / TEXTURE_SIZE);
            Box left = scan(image, 0, HALF, scaleX, scaleY);
            Box right = scan(image, HALF, FACE_SIZE, scaleX, scaleY);
            Box all = scan(image, 0, FACE_SIZE, scaleX, scaleY);
            if (all == null) return Optional.empty();
            return Optional.of(new Data(left, right, all));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    @Nullable
    private static Box scan(NativeImage image, int minX, int maxX, int scaleX, int scaleY) {
        int x0 = FACE_SIZE, y0 = FACE_SIZE, x1 = -1, y1 = -1;
        for (int y = 0; y < FACE_SIZE; y++) {
            for (int x = minX; x < maxX; x++) {
                boolean opaque = false;
                for (int sy = 0; sy < scaleY && !opaque; sy++) {
                    for (int sx = 0; sx < scaleX && !opaque; sx++) {
                        int px = (FACE_U + x) * scaleX + sx;
                        int py = (FACE_V + y) * scaleY + sy;
                        if (px < image.getWidth() && py < image.getHeight()) {
                            int alpha = (image.getPixelRGBA(px, py) >>> 24) & 0xFF;
                            if (alpha > 10) opaque = true;
                        }
                    }
                }
                if (opaque) {
                    if (x < x0) x0 = x;
                    if (y < y0) y0 = y;
                    if (x > x1) x1 = x;
                    if (y > y1) y1 = y;
                }
            }
        }
        if (x1 < x0 || y1 < y0) return null;
        return new Box(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }
}
