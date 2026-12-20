#!/usr/bin/env python3
"""Build every app icon in branding/overlay/ from the masters in this folder. Needs Pillow.

Run it after changing a master, then run scripts/rebrand.py to copy the overlay over the project.
"""

import re
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

BRANDING = Path(__file__).resolve().parent
ROOT = BRANDING.parent
OVERLAY = BRANDING / "overlay"
RES = "androidApp/src/main/res"
XCASSETS = "iosApp/Assets.xcassets"
DESKTOP = "desktopApp/src/desktopMain/resources"
SHARED = "shared/src/commonMain/composeResources/drawable"
ANDROID = "{http://schemas.android.com/apk/res/android}"


def measure_bars():
    """The bars of the foreground master as (left, top, right, bottom, color) on a 1024 canvas."""
    image = Image.open(BRANDING / "1_foreground.png").convert("RGBA")
    alpha = image.getchannel("A").point(lambda value: 255 if value > 127 else 0)
    runs = []
    for x in range(image.width):
        if alpha.crop((x, 0, x + 1, image.height)).getbbox():
            if runs and runs[-1][1] == x:
                runs[-1][1] = x + 1
            else:
                runs.append([x, x + 1])
    bars = []
    for left, right in runs:
        _, top, _, bottom = alpha.crop((left, 0, right, image.height)).getbbox()
        color = "#%02X%02X%02X" % image.getpixel(((left + right) // 2, image.height // 2))[:3]
        bars.append((left, top, right, bottom, color))
    return bars


BARS = measure_bars()
BACKGROUND = "#%02X%02X%02X" % Image.open(BRANDING / "2_background.png").convert("RGB").getpixel((512, 512))
BAR_COLORS = [bar[4] for bar in BARS]
# The adaptive icon safe zone is a circle of 66dp on the 108dp canvas.
SAFE_RADIUS = 1024 * 33 / 108
SAFE = min(
    1.0,
    SAFE_RADIUS
    / max(
        ((((l + r) / 2 - 512) ** 2 + (max(abs(t + (r - l) / 2 - 512), abs(b - (r - l) / 2 - 512))) ** 2) ** 0.5)
        + (r - l) / 2
        for l, t, r, b, _ in BARS
    ),
)
PREVIEW_SCALE = 1.2  # bar size in 4_preview.png relative to the foreground master
INSET_SCALE = 1.12  # for bitmaps that Android shows with a 12% inset
SPAN = (BARS[0][0], min(b[1] for b in BARS), BARS[-1][2], max(b[3] for b in BARS))


def scaled(scale, size=1024):
    k = size / 1024
    for left, top, right, bottom, color in BARS:
        yield tuple((512 + (v - 512) * scale) * k for v in (left, top, right, bottom)) + (color,)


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


def gradient_line(kind):
    left, top, right, bottom = SPAN
    if kind == "down":
        return (512, top), (512, bottom)
    if kind == "up-right":  # first color at the top right
        return (right, top), (left, bottom)
    return (left, top), (right, bottom)


def mask(size, scale, only=None):
    factor = 4
    image = Image.new("L", (size * factor, size * factor))
    draw = ImageDraw.Draw(image)
    for index, (left, top, right, bottom, _) in enumerate(scaled(scale, size * factor)):
        if only is None or index == only:
            draw.rounded_rectangle((left, top, right - 1, bottom - 1), (right - left) / 2, fill=255)
    return image.resize((size, size), Image.LANCZOS)


def bars(size, scale, fill=None, shadow=False):
    """The logo on a transparent canvas. fill: None (master colors), a color, per-bar list or gradient tuple."""
    result = Image.new("RGBA", (size, size))
    if shadow:
        blurred = mask(size, scale).filter(ImageFilter.GaussianBlur(size / 90))
        layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        layer.putalpha(blurred.point(lambda v: v * 2 // 5))
        result.alpha_composite(layer, (0, size // 90))
    if isinstance(fill, tuple):
        kind, colors = fill
        start, end = gradient_line(kind)
        fraction = lambda point: tuple(0.5 + (v - 512) * scale / 1024 for v in point)
        layer = gradient(size, fraction(start), fraction(end), colors).convert("RGBA")
        layer.putalpha(mask(size, scale))
        result.alpha_composite(layer)
        return result
    colors = fill if isinstance(fill, list) else [fill] * len(BARS) if fill else BAR_COLORS
    for index, color in enumerate(colors):
        layer = Image.new("RGBA", (size, size), rgb(color) + (255,))
        layer.putalpha(mask(size, scale, index))
        result.alpha_composite(layer)
    return result


def shape_mask(size, box, radius):
    factor = 4
    image = Image.new("L", (size * factor, size * factor))
    ImageDraw.Draw(image).rounded_rectangle(tuple(v * factor for v in box), radius * factor, fill=255)
    return image.resize((size, size), Image.LANCZOS)


def tile(size, margin=0.0, radius=0.225):
    """The full icon: rounded dark square with the logo."""
    inner = round(size * (1 - 2 * margin))
    image = Image.new("RGBA", (inner, inner), rgb(BACKGROUND) + (255,))
    image.alpha_composite(bars(inner, PREVIEW_SCALE))
    image.putalpha(shape_mask(inner, (0, 0, inner, inner), inner * radius))
    canvas = Image.new("RGBA", (size, size))
    canvas.paste(image, ((size - inner) // 2,) * 2)
    return canvas


def square(size, scale=1.0):
    image = Image.new("RGBA", (size, size), rgb(BACKGROUND) + (255,))
    image.alpha_composite(bars(size, scale))
    return image.convert("RGB")


def bar_path(left, top, right, bottom):
    r = (right - left) / 2
    return (
        f"M{left:.1f},{top + r:.1f} a{r:.1f},{r:.1f} 0 0 1 {2 * r:.1f},0 V{bottom - r:.1f} "
        f"a{r:.1f},{r:.1f} 0 0 1 {-2 * r:.1f},0 Z"
    )


def vector(scale, fill=None, dp=108, viewport=1024):
    shift = (viewport - 1024) / 2
    paths = [bar_path(*(v + shift for v in bar[:4])) for bar in scaled(scale)]
    head = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        + ('    xmlns:aapt="http://schemas.android.com/aapt"\n' if isinstance(fill, tuple) else "")
        + f'    android:width="{dp}dp"\n    android:height="{dp}dp"\n'
        f'    android:viewportWidth="{viewport:g}"\n    android:viewportHeight="{viewport:g}">\n'
    )
    if isinstance(fill, tuple):
        kind, colors = fill
        (x0, y0), (x1, y1) = (
            tuple(512 + (v - 512) * scale + shift for v in point) for point in gradient_line(kind)
        )
        items = "".join(
            f'                <item android:color="{color}" android:offset="{offset:g}" />\n'
            for color, offset in zip(colors, even(colors))
        )
        body = (
            f'    <path android:pathData="{" ".join(paths)}">\n'
            '        <aapt:attr name="android:fillColor">\n'
            f'            <gradient android:type="linear" android:startX="{x0:.0f}" android:startY="{y0:.0f}"\n'
            f'                android:endX="{x1:.0f}" android:endY="{y1:.0f}">\n'
            f"{items}            </gradient>\n        </aapt:attr>\n    </path>\n"
        )
    else:
        colors = fill if isinstance(fill, list) else [fill] * len(BARS) if fill else BAR_COLORS
        body = "".join(
            f'    <path android:fillColor="{color}" android:pathData="{path}" />\n'
            for color, path in zip(colors, paths)
        )
    return head + body + "</vector>\n"


def svg(scale, fill=None, background=None, radius=0, size=1024):
    colors = [fill] * len(BARS) if fill else BAR_COLORS
    body = f'<rect width="1024" height="1024" rx="{radius}" fill="{background}"/>' if background else ""
    body += "".join(
        f'<rect x="{l:.1f}" y="{t:.1f}" width="{r - l:.1f}" height="{b - t:.1f}" rx="{(r - l) / 2:.1f}" fill="{c}"/>'
        for (l, t, r, b, _), c in zip(scaled(scale), colors)
    )
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 1024 1024">{body}</svg>\n'


# Alternate launcher icons keep their upstream backgrounds and ids and take the Symphon logo.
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


def variant_art(name, size, scale):
    fill = VARIANTS[name]
    return bars(size, scale, fill, name in SHADOWED)


def variant_full(name, size, scale):
    image = background(name, size).convert("RGBA")
    image.alpha_composite(variant_art(name, size, scale))
    return image.convert("RGB")


def android():
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        tile(size, margin=0.04).save(out(f"{RES}/mipmap-{density}/ic_launcher.png"))
        tile(size, margin=0.02, radius=0.5).save(out(f"{RES}/mipmap-{density}/ic_launcher_round.png"))
    write_text(f"{RES}/drawable/ic_launcher_foreground.xml", vector(SAFE))
    write_text(f"{RES}/drawable/ic_launcher_monochrome.xml", vector(SAFE, WHITE))
    # 24dp status bar icon: a white silhouette with 2dp of padding.
    width = SPAN[2] - SPAN[0]
    write_text(f"{RES}/drawable/ic_notification.xml", vector(1.0, WHITE, dp=24, viewport=width * 24 / 20))
    for name in ("gradient", "train"):
        write_text(f"{RES}/drawable/app_icon_{name}_monochrome.xml", vector(SAFE * 0.9, WHITE))

    for name in VARIANTS:
        adaptive = ROOT / RES / f"drawable/app_icon_{name}_adaptive_foreground.xml"
        if adaptive.exists() and "<inset" not in adaptive.read_text(encoding="utf-8"):
            write_text(f"{RES}/drawable/{adaptive.name}", vector(SAFE, VARIANTS[name]))
        if (ROOT / RES / f"drawable/app_icon_{name}_foreground.xml").exists():
            write_text(f"{RES}/drawable/app_icon_{name}_foreground.xml", vector(INSET_SCALE, VARIANTS[name]))
        foreground = f"{RES}/drawable-nodpi/app_icon_{name}_foreground.webp"
        if (ROOT / foreground).exists():
            if name.startswith("neural"):  # these foregrounds are full-bleed artwork
                image = variant_full(name, 512, INSET_SCALE)
            else:
                image = variant_art(name, 512, INSET_SCALE)
            image.save(out(foreground), lossless=True)
        full = f"{RES}/drawable-nodpi/app_icon_{name}_full.webp"
        if (ROOT / full).exists():
            variant_full(name, 512, INSET_SCALE).save(out(full), lossless=True)


def ios():
    square(1024, PREVIEW_SCALE).save(out(f"{XCASSETS}/AppIcon.appiconset/AppIcon.png"))
    for name in VARIANTS:
        variant_full(name, 1024, 1.1).save(out(f"{XCASSETS}/{name.upper()}.appiconset/AppIcon.png"))


def desktop_and_store():
    for path in (f"{DESKTOP}/logo.png", f"{DESKTOP}/logo_dark.png", f"{SHARED}/logo.png", "flatpak/com.metrolist.desktop.png"):
        tile(512).save(out(path))
    shutil.copyfile(BRANDING / "symphon.ico", out(f"{DESKTOP}/logo.ico"))
    # macOS icons keep a transparent margin around the rounded square.
    tile(1024, margin=100 / 1024).save(out(f"{DESKTOP}/logo.icns"))
    for path in (f"{DESKTOP}/logo.svg", "flatpak/com.metrolist.desktop.svg"):
        write_text(path, svg(PREVIEW_SCALE, background=BACKGROUND, radius=230))
    write_text(f"{SHARED}/logo_foreground.xml", vector(SAFE, WHITE))
    for path in ("assets/ic_launcher-playstore.png", "fastlane/metadata/android/en-US/images/icon.png"):
        square(512, PREVIEW_SCALE).save(out(path))
    for folder, fill, color in (
        ("gradient/dark", "#7BA0FF", BLACK),
        ("gradient/light", "#7BA0FF", WHITE),
        ("train/black", WHITE, BLACK),
        ("train/white", BLACK, WHITE),
    ):
        write_text(f"assets/app-icons/{folder}/foreground.svg", svg(1.1, fill))
        write_text(f"assets/app-icons/{folder}/full.svg", svg(1.1, fill, color))


def main():
    shutil.rmtree(OVERLAY, ignore_errors=True)
    android()
    ios()
    desktop_and_store()
    print(f"{sum(1 for p in OVERLAY.rglob('*') if p.is_file())} files, safe scale {SAFE:.3f}")


if __name__ == "__main__":
    main()
