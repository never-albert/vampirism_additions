package com.never_albert.vampirismadditions.heritage;

import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Backport of Vampirism 2.0 HeritageName (Forge 1.20.1).
 */
public record HeritageName(List<Segment> segments) {
    public static final HeritageName EMPTY = new HeritageName(List.of());

    public HeritageName {
        segments = List.copyOf(segments);
    }

    public static HeritageName literal(String text) {
        if (text == null || text.isEmpty()) return EMPTY;
        return new HeritageName(List.of(new Segment(text, Effect.NONE)));
    }

    public static HeritageName parse(String text) {
        if (text == null || text.isEmpty()) return EMPTY;
        List<Segment> segments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        Effect effect = Effect.NONE;
        for (char c : text.toCharArray()) {
            Effect opened = Effect.byOpening(c);
            Effect closed = Effect.byClosing(c);
            if (opened != null) {
                if (effect != Effect.NONE) return literal(text);
                addSegment(segments, current, effect);
                effect = opened;
            } else if (closed != null) {
                if (effect != closed || current.isEmpty()) return literal(text);
                addSegment(segments, current, effect);
                effect = Effect.NONE;
            } else {
                current.append(c);
            }
        }
        if (effect != Effect.NONE) return literal(text);
        addSegment(segments, current, effect);
        return new HeritageName(segments);
    }

    private static void addSegment(List<Segment> segments, StringBuilder text, Effect effect) {
        if (!text.isEmpty()) {
            segments.add(new Segment(text.toString(), effect));
            text.setLength(0);
        }
    }

    public boolean isEmpty() {
        return this.segments.isEmpty();
    }

    public String plain() {
        return this.segments.stream().map(Segment::text).collect(Collectors.joining());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.segments.size());
        for (Segment s : this.segments) {
            buf.writeUtf(s.text());
            buf.writeEnum(s.effect());
        }
    }

    public static HeritageName read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Segment> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Segment(buf.readUtf(), buf.readEnum(Effect.class)));
        }
        return new HeritageName(list);
    }

    public record Segment(String text, Effect effect) {}

    public enum Effect {
        NONE(null, null),
        INK('[', ']'),
        CORRUPTED('{', '}');

        private final @Nullable Character opening;
        private final @Nullable Character closing;

        Effect(@Nullable Character opening, @Nullable Character closing) {
            this.opening = opening;
            this.closing = closing;
        }

        private static @Nullable Effect byOpening(char c) {
            for (Effect e : values()) if (e.opening != null && e.opening == c) return e;
            return null;
        }

        private static @Nullable Effect byClosing(char c) {
            for (Effect e : values()) if (e.closing != null && e.closing == c) return e;
            return null;
        }
    }
}
