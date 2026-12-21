#!/usr/bin/env python3
"""Build every app icon in branding/overlay/ from the masters in this folder. Needs Pillow.

Masters (1024 px unless noted):
  1_foreground.png  the record on a transparent canvas, the adaptive icon foreground
  2_background.png  the flat background color
  3_monochrome.png  the record as a one-color mask, the themed icon layer and the shape that alternate icons recolor
  4_preview.png     the full icon, a rounded square with transparent corners
  icon-512.png      the same icon at 512 px

Run it after changing a master, then run scripts/rebrand.py to copy the overlay over the project.
It also writes branding/oto.ico, which scripts/rebrand.py ships as logo.ico.
"""

import base64
import io
import shutil
import struct
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

BRANDING = Path(__file__).resolve().parent
ROOT = BRANDING.parent
OVERLAY = BRANDING / "overlay"
RES = "androidApp/src/main/res"
XCASSETS = "iosApp/Assets.xcassets"
DESKTOP = "desktopApp/src/desktopMain/resources"
SHARED = "shared/src/commonMain/composeResources/drawable"
ANDROID = "{http://schemas.android.com/apk/res/android}"

FOREGROUND = Image.open(BRANDING / "1_foreground.png").convert("RGBA")
MONOCHROME = Image.open(BRANDING / "3_monochrome.png").convert("RGBA").getchannel("A")
PREVIEW = Image.open(BRANDING / "4_preview.png").convert("RGBA")
STORE = Image.open(BRANDING / "icon-512.png").convert("RGBA")
BACKGROUND = "#%02X%02X%02X" % Image.open(BRANDING / "2_background.png").convert("RGB").getpixel((512, 512))
BOX = FOREGROUND.getchannel("A").getbbox()
DISC = FOREGROUND.crop(BOX)
SHAPE = MONOCHROME.crop(BOX)
# The character on the label: the cream pixels of the foreground.
_red, _green, _blue = DISC.convert("RGB").split()
KANJI = ImageChops.darker(ImageChops.darker(_red, _green), _blue).point(
    lambda v: max(0, min(255, (v - 150) * 255 // 70))
)
# The disc covers this share of the foreground master and of the 4_preview.png icon.
MASTER_FRACTION = (BOX[2] - BOX[0]) / 1024
PREVIEW_FRACTION = 0.78125
# The adaptive icon safe zone is a circle of 66dp on the 108dp canvas.
SAFE_FRACTION = 66 / 108
FULL_FRACTION = PREVIEW_FRACTION  # for icons drawn edge to edge, which Android shows inside a 12% inset


def out(path):
    target = OVERLAY / path
    target.parent.mkdir(parents=True, exist_ok=True)
    return target


def write_text(path, text):
    out(path).write_bytes(text.encode("utf-8"))


def rgb(color):
    value = color.lstrip("#")[-6:]
    return tuple(int(value[i : i + 2], 16) for i in (0, 2, 4))


def ramp(colors, offsets, t):
    for i in range(1, len(colors)):
        if t <= offsets[i]:
            f = max(0.0, (t - offsets[i - 1]) / ((offsets[i] - offsets[i - 1]) or 1))
            return tuple(round(a + (b - a) * f) for a, b in zip(rgb(colors[i - 1]), rgb(colors[i])))
    return rgb(colors[-1])


def even(colors):
    return [i / (len(colors) - 1) for i in range(len(colors))]


def gradient(size, start, end, colors, offsets=None):
    """A linear gradient; start and end are fractions of the image."""
    offsets = offsets or even(colors)
    n = 256
    dx, dy = end[0] - start[0], end[1] - start[1]
    length = dx * dx + dy * dy
    image = Image.new("RGB", (n, n))
    image.putdata(
        [
            ramp(colors, offsets, ((x / (n - 1) - start[0]) * dx + (y / (n - 1) - start[1]) * dy) / length)
            for y in range(n)
            for x in range(n)
        ]
    )
    return image.resize((size, size), Image.BICUBIC)


def place(layer, size, fraction):
    """The cropped disc layer scaled to a share of a transparent square canvas and centered."""
    diameter = round(size * fraction)
    canvas = Image.new(layer.mode, (size, size))
    canvas.paste(layer.resize((diameter, diameter), Image.LANCZOS), ((size - diameter) // 2,) * 2)
    return canvas


def full_color(size, fraction):
    return place(DISC, size, fraction)


def gradient_line(kind, fraction):
    low, high = 0.5 - fraction / 2, 0.5 + fraction / 2
    if kind == "down":
        return (0.5, low), (0.5, high)
    if kind == "up-right":  # first color at the top right
        return (high, low), (low, high)
    return (low, low), (high, high)


def luminance(color):
    channels = [v / 255 for v in rgb(color)]
    channels = [v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4 for v in channels]
    return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2]


def contrast(a, b):
    high, low = max(a, b), min(a, b)
    return (high + 0.05) / (low + 0.05)


def stops(fill):
    return fill[1] if isinstance(fill, tuple) else fill if isinstance(fill, list) else [fill]


def kanji_color(name, fill):
    """None when the character that the record mask cuts out shows its backdrop well enough, else black or white."""
    if isinstance(fill, list):
        return None
    backdrop = background(name, 64)
    kanji = place(KANJI, 64, 0.78).point(lambda v: 255 if v > 127 else 0)
    pixels = [p for p, m in zip(backdrop.getdata(), kanji.getdata()) if m]
    mean = tuple(sum(p[i] for p in pixels) // max(1, len(pixels)) for i in range(3))
    lb = luminance("#%02X%02X%02X" % mean)
    lf = sum(luminance(c) for c in stops(fill)) / len(stops(fill))
    if contrast(lf, lb) >= 3.2:
        return None
    return BLACK if contrast(lf, 0) > contrast(lf, 1) else WHITE


def recolored(size, fraction, fill, shadow=False, kanji=None):
    """The record as a one-color mask filled with a color, a gradient tuple or a list of vertical stripes."""
    mask = place(SHAPE, size, fraction)
    if isinstance(fill, tuple):
        kind, colors = fill
        start, end = gradient_line(kind, fraction)
        layer = gradient(size, start, end, colors).convert("RGBA")
    elif isinstance(fill, list):
        layer = Image.new("RGBA", (size, size))
        low = round(size * (0.5 - fraction / 2))
        width = size * fraction / len(fill)
        for index, color in enumerate(fill):
            left = low + round(index * width)
            right = low + round((index + 1) * width) if index + 1 < len(fill) else size
            layer.paste(rgb(color) + (255,), (left, 0, right, size))
    else:
        layer = Image.new("RGBA", (size, size), rgb(fill) + (255,))
    layer.putalpha(mask)
    result = Image.new("RGBA", (size, size))
    if kanji:
        letters = Image.new("RGBA", (size, size), rgb(kanji) + (255,))
        letters.putalpha(place(KANJI, size, fraction))
        result.alpha_composite(letters)
    if shadow:
        blurred = mask.filter(ImageFilter.GaussianBlur(size / 90))
        glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        glow.putalpha(blurred.point(lambda v: v * 2 // 5))
        result.alpha_composite(glow, (0, max(1, size // 90)))
    result.alpha_composite(layer)
    return result


def tile(size):
    """The full icon: a rounded square with transparent corners."""
    return (STORE if size == 512 else PREVIEW).resize((size, size), Image.LANCZOS)


def round_tile(size):
    mask = Image.new("L", (size * 4, size * 4))
    ImageDraw.Draw(mask).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    image = Image.new("RGBA", (size, size), rgb(BACKGROUND) + (255,))
    image.alpha_composite(full_color(size, 0.74))
    image.putalpha(mask.resize((size, size), Image.LANCZOS))
    return image


def square(size, fraction=PREVIEW_FRACTION):
    """The full icon without transparency, for stores and iOS."""
    image = Image.new("RGBA", (size, size), rgb(BACKGROUND) + (255,))
    image.alpha_composite(full_color(size, fraction))
    return image.convert("RGB")


def png_bytes(image):
    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    return buffer.getvalue()


def circle(cx, cy, r):
    return f"M{cx - r:g},{cy:g} a{r:g},{r:g} 0 1 0 {2 * r:g},0 a{r:g},{r:g} 0 1 0 {-2 * r:g},0 Z"


def notification():
    """A 24dp status bar silhouette of the record: disc, groove, label and spindle hole, even-odd filled."""
    path = " ".join(circle(12, 12, r) for r in (10, 7.8, 6.4, 1.4))
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n    android:height="24dp"\n'
        '    android:viewportWidth="24"\n    android:viewportHeight="24">\n'
        f'    <path android:fillColor="#FFFFFF" android:fillType="evenOdd" android:pathData="{path}" />\n'
        "</vector>\n"
    )


def svg(image, size=1024):
    """The icon as an SVG that carries the artwork as an embedded PNG."""
    data = base64.b64encode(png_bytes(image)).decode("ascii")
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="{size}" '
        f'height="{size}" viewBox="0 0 {size} {size}"><image width="{size}" height="{size}" '
        f'xlink:href="data:image/png;base64,{data}"/></svg>\n'
    )


def write_ico(path, sizes):
    """A Windows icon with PNG entries. Small sizes show the bare record, which stays sharp in the tray."""
    entries = []
    for size in sizes:
        image = full_color(size, 0.96) if size <= 32 else tile(size)
        entries.append((size, png_bytes(image)))
    header = struct.pack("<HHH", 0, 1, len(entries))
    offset = 6 + 16 * len(entries)
    directory = b""
    body = b""
    for size, data in entries:
        directory += struct.pack("<BBBBHHII", size % 256, size % 256, 0, 0, 1, 32, len(data), offset + len(body))
        body += data
    path.write_bytes(header + directory + body)


# Alternate launcher icons keep their upstream backgrounds, ids and color schemes and take the Oto record.
WHITE = "#FFFFFF"
BLACK = "#000000"
VARIANTS = {
    "arctic_haze": ("down", ["#2F4F6B", "#587D99"]),
    "aurum_dark": ("down-right", ["#F6E0A0", "#DCAE4C", "#B27F26"]),
    "aurum_light": "#0B0A08",
    "deep_teal": WHITE,
    "electric_lime": "#111111",
    "ember": WHITE,
    "gradient": ("up-right", ["#4F8FFF", "#A9AAFF"]),
    "gradient_light": ("up-right", ["#4F8FFF", "#A9AAFF"]),
    "grape": WHITE,
    "haze_dark": WHITE,
    "lavender": "#1C1033",
    "lavender_leap": ("down", ["#7B55C8", "#4A2A90"]),
    "leap_dark": WHITE,
    "metromallow": ("down", ["#F6EEE3", "#D9C3AC"]),
    "midnight_blue": WHITE,
    "neural_aero": ("down", ["#86FFCB", "#64E6F5", "#F54FD0", "#FF86FF"]),
    "neural_synth": ("down", ["#FFB060", "#FF7AAE", "#F24FD8", "#5B72E8"]),
    "palestine": ["#E4312B", WHITE, "#009639", WHITE, "#E4312B"],
    "pink_sass": WHITE,
    "plus": ("down-right", ["#AAB2BE", "#929BA8"]),
    "pride_special": "#EDEDED",
    "pride_spectrum": ("down", ["#FF3B30", "#FF9500", "#FFCC00", "#34C759", "#2F80ED", "#9B51E0"]),
    "static": WHITE,
    "train_black": WHITE,
    "train_white": BLACK,
    "zenith_black": BLACK,
    "zenith_white": WHITE,
}
SHADOWED = {"gradient", "gradient_light", "metromallow", "pride_special", "static", "lavender_leap"}


def background(name, size):
    """Render an upstream alternate icon background, which is a bitmap, a shape or a one-path vector."""
    bitmap = ROOT / RES / f"drawable-nodpi/app_icon_{name}_background.webp"
    if bitmap.exists():
        return Image.open(bitmap).convert("RGB").resize((size, size), Image.BICUBIC)
    tree = ET.parse(ROOT / RES / f"drawable/app_icon_{name}_background.xml").getroot()
    node = tree.find(".//gradient")
    if node is None:
        solid = tree.find("solid")
        color = solid.get(f"{ANDROID}color") if solid is not None else tree.find("path").get(f"{ANDROID}fillColor")
        return Image.new("RGB", (size, size), rgb(color))
    value = lambda key: float(node.get(f"{ANDROID}{key}"))
    items = node.findall("item")
    colors = [item.get(f"{ANDROID}color") for item in items]
    offsets = [float(item.get(f"{ANDROID}offset")) for item in items]
    width = float(tree.get(f"{ANDROID}viewportWidth"))
    if node.get(f"{ANDROID}type") == "radial":
        cx, cy, radius = value("centerX"), value("centerY"), value("gradientRadius")
        image = Image.new("RGB", (256, 256))
        image.putdata(
            [
                ramp(colors, offsets, (((x * width / 255 - cx) ** 2 + (y * width / 255 - cy) ** 2) ** 0.5) / radius)
                for y in range(256)
                for x in range(256)
            ]
        )
        return image.resize((size, size), Image.BICUBIC)
    start = (value("startX") / width, value("startY") / width)
    end = (value("endX") / width, value("endY") / width)
    return gradient(size, start, end, colors, offsets)


def variant_art(name, size, fraction):
    return recolored(size, fraction, VARIANTS[name], name in SHADOWED, KANJI_COLORS[name])


def variant_full(name, size, fraction):
    image = background(name, size).convert("RGBA")
    image.alpha_composite(variant_art(name, size, fraction))
    return image.convert("RGB")


# Variants whose background is too close to their fill color show the character in black or white instead.
KANJI_COLORS = {name: kanji_color(name, fill) for name, fill in VARIANTS.items()}


def raster(path, image):
    """Write a bitmap drawable. Vector drawables of the same name in the project are removed by rebrand.py."""
    if path.endswith(".webp"):
        image.save(out(path), lossless=True)
    else:
        image.save(out(path))


def android():
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        tile(size).save(out(f"{RES}/mipmap-{density}/ic_launcher.png"))
        round_tile(size).save(out(f"{RES}/mipmap-{density}/ic_launcher_round.png"))
    nodpi = f"{RES}/drawable-nodpi"
    full_color(432, SAFE_FRACTION).save(out(f"{nodpi}/ic_launcher_foreground.png"))
    recolored(432, SAFE_FRACTION, WHITE).save(out(f"{nodpi}/ic_launcher_monochrome.png"))
    write_text(f"{RES}/drawable/ic_notification.xml", notification())
    for name in ("gradient", "train"):
        recolored(432, SAFE_FRACTION * 0.9, WHITE).save(out(f"{nodpi}/app_icon_{name}_monochrome.png"))
    # The Android TV banner is 320x180.
    banner = Image.new("RGB", (320, 180), rgb(BACKGROUND))
    banner.paste(full_color(144, 0.9), (88, 18), full_color(144, 0.9))
    banner.save(out(f"{RES}/mipmap-xhdpi/tv_banner.png"))

    for name in VARIANTS:
        adaptive = ROOT / RES / f"drawable/app_icon_{name}_adaptive_foreground.xml"
        adaptive_webp = ROOT / RES / f"drawable-nodpi/app_icon_{name}_adaptive_foreground.webp"
        if (adaptive.exists() and "<inset" not in adaptive.read_text(encoding="utf-8")) or adaptive_webp.exists():
            raster(f"{nodpi}/app_icon_{name}_adaptive_foreground.webp", variant_art(name, 432, SAFE_FRACTION))
        for folder in ("drawable", "drawable-nodpi"):
            for suffix in ("xml", "webp"):
                if (ROOT / RES / f"{folder}/app_icon_{name}_foreground.{suffix}").exists():
                    if name.startswith("neural"):  # these foregrounds are full-bleed artwork
                        image = variant_full(name, 512, FULL_FRACTION)
                    else:
                        image = variant_art(name, 512, FULL_FRACTION)
                    raster(f"{nodpi}/app_icon_{name}_foreground.webp", image)
        if (ROOT / RES / f"drawable-nodpi/app_icon_{name}_full.webp").exists():
            raster(f"{nodpi}/app_icon_{name}_full.webp", variant_full(name, 512, FULL_FRACTION))


def ios():
    square(1024).save(out(f"{XCASSETS}/AppIcon.appiconset/AppIcon.png"))
    for name in VARIANTS:
        variant_full(name, 1024, FULL_FRACTION).save(out(f"{XCASSETS}/{name.upper()}.appiconset/AppIcon.png"))


def desktop_and_store():
    for path in (f"{DESKTOP}/logo.png", f"{DESKTOP}/logo_dark.png", f"{SHARED}/logo.png", "flatpak/com.metrolist.desktop.png"):
        STORE.save(out(path))
    write_ico(BRANDING / "oto.ico", (16, 24, 32, 48, 64, 128, 256))
    shutil.copyfile(BRANDING / "oto.ico", out(f"{DESKTOP}/logo.ico"))
    # macOS icons keep a transparent margin around the rounded square.
    mac = Image.new("RGBA", (1024, 1024))
    mac.paste(PREVIEW.resize((824, 824), Image.LANCZOS), (100, 100))
    mac.save(out(f"{DESKTOP}/logo.icns"))
    for path in (f"{DESKTOP}/logo.svg", "flatpak/com.metrolist.desktop.svg"):
        write_text(path, svg(PREVIEW))
    for path in ("assets/ic_launcher-playstore.png", "fastlane/metadata/android/en-US/images/icon.png"):
        square(512).save(out(path))
    for folder, fill, color in (
        ("gradient/dark", "#7BA0FF", BLACK),
        ("gradient/light", "#7BA0FF", WHITE),
        ("train/black", WHITE, BLACK),
        ("train/white", BLACK, WHITE),
    ):
        art = recolored(512, FULL_FRACTION, fill)
        flat = Image.new("RGBA", (512, 512), rgb(color) + (255,))
        flat.alpha_composite(art)
        write_text(f"assets/app-icons/{folder}/foreground.svg", svg(art, 512))
        write_text(f"assets/app-icons/{folder}/full.svg", svg(flat, 512))


def main():
    shutil.rmtree(OVERLAY, ignore_errors=True)
    android()
    ios()
    desktop_and_store()
    print(f"{sum(1 for p in OVERLAY.rglob('*') if p.is_file())} files, background {BACKGROUND}")
    print("character recolored for contrast:", {k: v for k, v in KANJI_COLORS.items() if v})


if __name__ == "__main__":
    main()
