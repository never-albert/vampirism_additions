#!/usr/bin/env python3
"""
Reusable CurseForge screenshot banner generator for Vampirism Additions.

Single image:
    python tools/label_screenshot.py input.png -o ref/screenshots/labeled/out.png -t "Dracula" -s "3-Phase Boss Fight"

Remove Minecraft top-right status effect icon:
    python tools/label_screenshot.py input.png -o out.png -t "Blood Moon" -s "Nocturnal Event" --remove-effect-icon

Batch mode (JSON list of objects with input, output, title, subtitle, remove_effect_icon, position):
    python tools/label_screenshot.py --batch manifest.json
"""

from __future__ import annotations

import argparse
import json
import os
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

TITLE_FONT_CANDIDATES = [
    r"C:\Windows\Fonts\georgiab.ttf",
    r"C:\Windows\Fonts\timesbd.ttf",
    r"C:\Windows\Fonts\segoeuib.ttf",
    r"C:\Windows\Fonts\arialbd.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
]

SUBTITLE_FONT_CANDIDATES = [
    r"C:\Windows\Fonts\segoeui.ttf",
    r"C:\Windows\Fonts\arial.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
]


def pick_font(candidates: list[str], size: int) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    for path in candidates:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def label_screenshot(
    input_path: str | Path,
    output_path: str | Path,
    title: str,
    subtitle: str = "",
    *,
    remove_effect_icon: bool = False,
    position: str = "top",
    accent_color: tuple[int, int, int] = (192, 26, 48),
    bg_color: tuple[int, int, int, int] = (18, 4, 9, 222),
) -> Path:
    img = Image.open(input_path).convert("RGBA")
    width, height = img.size
    scale = width / 1920.0

    # Optional cleanup of top-right Minecraft status effect icon (e.g., Fire Resistance)
    if remove_effect_icon:
        icon_w = max(24, int(120 * scale))
        icon_h = max(24, int(120 * scale))
        clean_patch = img.crop((width - icon_w * 2, 0, width - icon_w, icon_h)).transpose(
            Image.FLIP_LEFT_RIGHT
        )
        img.paste(clean_patch, (width - icon_w, 0))

    # Subtle vignette behind banner edge for readability
    vignette = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    vd = ImageDraw.Draw(vignette)
    vig_h = int(200 * scale)
    if position == "top":
        for y in range(min(vig_h, height)):
            alpha = int(135 * (1.0 - y / vig_h) ** 1.6)
            vd.line([(0, y), (width, y)], fill=(8, 2, 4, alpha))
    else:
        for i in range(min(vig_h, height)):
            y = height - 1 - i
            alpha = int(135 * (1.0 - i / vig_h) ** 1.6)
            vd.line([(0, y), (width, y)], fill=(8, 2, 4, alpha))
    img = Image.alpha_composite(img, vignette)

    title_font = pick_font(TITLE_FONT_CANDIDATES, max(24, int(64 * scale)))
    sub_font = pick_font(SUBTITLE_FONT_CANDIDATES, max(14, int(26 * scale)))

    measure_draw = ImageDraw.Draw(img)
    tb = measure_draw.textbbox((0, 0), title, font=title_font)
    tw, th = tb[2] - tb[0], tb[3] - tb[1]

    if subtitle:
        sb = measure_draw.textbbox((0, 0), subtitle, font=sub_font)
        sw, sh = sb[2] - sb[0], sb[3] - sb[1]
        gap = int(10 * scale)
    else:
        sb = (0, 0, 0, 0)
        sw, sh, gap = 0, 0, 0

    pad_x = int(52 * scale)
    pad_y = int(22 * scale)
    box_w = max(tw, sw) + pad_x * 2
    box_h = th + gap + sh + pad_y * 2
    box_x = (width - box_w) // 2
    margin = int(34 * scale)
    box_y = margin if position == "top" else height - box_h - margin
    radius = int(18 * scale)

    # Outer drop shadow
    shadow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle(
        [box_x, box_y + int(6 * scale), box_x + box_w, box_y + box_h + int(6 * scale)],
        radius=radius,
        fill=(0, 0, 0, 175),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=max(2, int(10 * scale))))
    img = Image.alpha_composite(img, shadow)

    # Rounded backdrop pill + crimson border + accent highlight line
    overlay = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    od.rounded_rectangle(
        [box_x, box_y, box_x + box_w, box_y + box_h],
        radius=radius,
        fill=bg_color,
        outline=(*accent_color, 240),
        width=max(2, int(3 * scale)),
    )
    inset = int(28 * scale)
    od.line(
        [
            (box_x + inset, box_y + box_h - int(4 * scale)),
            (box_x + box_w - inset, box_y + box_h - int(4 * scale)),
        ],
        fill=(min(255, accent_color[0] + 28), min(255, accent_color[1] + 16), min(255, accent_color[2] + 18), 130),
        width=max(1, int(2 * scale)),
    )

    tx = (width - tw) // 2 - tb[0]
    ty = box_y + pad_y - tb[1]
    od.text((tx + int(2 * scale), ty + int(2 * scale)), title, font=title_font, fill=(0, 0, 0, 210))
    od.text((tx, ty), title, font=title_font, fill=(252, 245, 246, 255))

    if subtitle:
        sx = (width - sw) // 2 - sb[0]
        sy = box_y + pad_y + th + gap - sb[1]
        od.text((sx + 1, sy + 1), subtitle, font=sub_font, fill=(0, 0, 0, 180))
        od.text((sx, sy), subtitle, font=sub_font, fill=(235, 168, 178, 245))

    out_path = Path(output_path)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    final = Image.alpha_composite(img, overlay).convert("RGB")
    final.save(out_path, optimize=True)
    return out_path


def main() -> None:
    parser = argparse.ArgumentParser(description="Add gothic CurseForge banners to screenshots.")
    parser.add_argument("input", nargs="?", help="Input screenshot path")
    parser.add_argument("-o", "--output", help="Output PNG path")
    parser.add_argument("-t", "--title", help="Banner title text")
    parser.add_argument("-s", "--subtitle", default="", help="Optional banner subtitle text")
    parser.add_argument("--position", choices=["top", "bottom"], default="top", help="Banner position")
    parser.add_argument("--remove-effect-icon", action="store_true", help="Erase top-right Minecraft effect icon")
    parser.add_argument("--batch", help="Path to JSON manifest list of screenshot entries")
    args = parser.parse_args()

    if args.batch:
        entries = json.loads(Path(args.batch).read_text(encoding="utf-8"))
        for entry in entries:
            out = label_screenshot(
                entry["input"],
                entry["output"],
                entry["title"],
                entry.get("subtitle", ""),
                remove_effect_icon=bool(entry.get("remove_effect_icon", False)),
                position=entry.get("position", "top"),
            )
            print(f"Saved: {out}")
        return

    if not args.input or not args.output or not args.title:
        parser.error("Provide input, -o/--output, and -t/--title (or use --batch manifest.json)")

    out = label_screenshot(
        args.input,
        args.output,
        args.title,
        args.subtitle,
        remove_effect_icon=args.remove_effect_icon,
        position=args.position,
    )
    print(f"Saved: {out}")


if __name__ == "__main__":
    main()
