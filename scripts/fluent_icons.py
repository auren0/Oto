#!/usr/bin/env python3
"""Replace the app's Material glyphs with Microsoft's Fluent System Icons (MIT).

Run `python3 -I scripts/fluent_icons.py` after merging upstream (rebrand.py calls it
too). It is idempotent:

- writes shared/.../ui/icons/FluentIcons.kt,
- points every MetrolistIcons/SongStatusIcons property at it, so call sites stay as
  upstream wrote them,
- swaps the path of the Android glyph drawables.

SVGs are cached in assets/fluent-icons/ and only missing ones are downloaded, from the
package Microsoft builds out of github.com/microsoft/fluentui-system-icons.
Entries without a mapping keep their Material glyph and are reported. To resolve a
merge conflict in a rewritten file, take the upstream side and run this again. To change the mapping of
an already rewritten entry, check out the upstream version of its icon file first.
"""

from __future__ import annotations

from pathlib import Path
import re
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
ICON_DIR = ROOT / "shared/src/commonMain/kotlin/com/metrolist/shared/ui/icons"
DRAWABLE_DIR = ROOT / "androidApp/src/main/res/drawable"
SVG_DIR = ROOT / "assets/fluent-icons"
VERSION = "1.1.348"
URL = f"https://unpkg.com/@fluentui/svg-icons@{VERSION}/icons/"
ICON_FILES = (
    "MetrolistIcons.kt",
    "MetrolistIconsFilled.kt",
    "MetrolistIconsOutlined.kt",
    "MetrolistIconsRounded.kt",
    "SongStatusIcons.kt",
)

# Material property name -> Fluent icon name.
ICONS = {
    "AccountCircle": "person_circle",
    "AccountTree": "organization",
    "Adb": "bug",
    "Add": "add",
    "AddAlert": "alert_urgent",
    "AddLink": "link_add",
    "Album": "album",
    "Api": "plug_connected",
    "ArrowBack": "arrow_left",
    "ArrowForward": "arrow_right",
    "AudioCapture": "mic_record",
    "AutoAwesome": "sparkle",
    "Backup": "cloud_arrow_up",
    "BarChart": "data_bar_vertical",
    "BarChart4Bars": "data_bar_vertical_ascending",
    "Bedtime": "weather_moon",
    "Block": "prohibited",
    "Bookmark": "bookmark",
    "Brightness4": "dark_theme",
    "BrokenImage": "image_off",
    "Cached": "arrow_sync",
    "Cast": "cast",
    "Check": "checkmark",
    "ChevronLeft": "chevron_left",
    "ChevronRight": "chevron_right",
    "Clear": "dismiss",
    "Close": "dismiss",
    "ClosedCaption": "closed_caption",
    "CloudUpload": "cloud_arrow_up",
    "Computer": "desktop",
    "ContentCopy": "copy",
    "CropSquare": "maximize",
    "DarkMode": "weather_moon",
    "Delete": "delete",
    "Description": "document_text",
    "DeviceUnknown": "question_circle",
    "Devices": "phone_laptop",
    "DirectionsCar": "vehicle_car",
    "Download": "arrow_download",
    "Downloaded": "arrow_circle_down",
    "DragHandle": "re_order",
    "DragIndicator": "re_order_dots_vertical",
    "Edit": "edit",
    "Equalizer": "device_eq",
    "Error": "error_circle",
    "Extension": "puzzle_piece",
    "FastForward": "fast_forward",
    "Favorite": "heart",
    "FavoriteBorder": "heart",
    "FormatAlignCenter": "text_align_center",
    "FormatListBulleted": "text_bullet_list",
    "Forum": "chat_multiple",
    "Fullscreen": "full_screen_maximize",
    "FullscreenExit": "full_screen_minimize",
    "GridView": "grid",
    "Group": "people",
    "Groups": "people_team",
    "Headphones": "headphones",
    "History": "history",
    "Home": "home",
    "HorizontalRule": "subtract",
    "HourglassBottom": "hourglass",
    "Image": "image",
    "Info": "info",
    "InsertChart": "data_histogram",
    "KeepOff": "pin_off",
    "Key": "key",
    "KeyboardArrowDown": "chevron_down",
    "KeyboardArrowLeft": "chevron_left",
    "KeyboardArrowRight": "chevron_right",
    "KeyboardArrowUp": "chevron_up",
    "Language": "globe",
    "LibraryAdd": "collections_add",
    "LibraryAddCheck": "checkbox_checked",
    "LibraryMusic": "library",
    "LightMode": "weather_sunny",
    "Liked": "heart",
    "Link": "link",
    "List": "list",
    "Lock": "lock_closed",
    "LockOpen": "lock_open",
    "Login": "person_arrow_right",
    "Logout": "sign_out",
    "Lyrics": "comment_note",
    "Menu": "navigation",
    "MenuOpen": "panel_left_contract",
    "Mic": "mic",
    "MoreHoriz": "more_horizontal",
    "MoreVert": "more_vertical",
    "Movie": "video_clip",
    "MusicHistory": "music_note_1",
    "MusicNote": "music_note_2",
    "NavigateNext": "chevron_right",
    "NewReleases": "new",
    "NotificationsNone": "alert",
    "OfflinePin": "checkmark_circle",
    "OpenInNew": "open",
    "Palette": "color",
    "Pause": "pause",
    "PeopleOutline": "people",
    "Person": "person",
    "PersonAdd": "person_add",
    "PersonRemove": "person_delete",
    "PhoneAndroid": "phone",
    "PhoneIphone": "phone",
    "PictureInPicture": "picture_in_picture",
    "PlayArrow": "play",
    "PlaylistAdd": "text_bullet_list_add",
    "PlaylistPlay": "text_bullet_list",
    "Podcasts": "live",
    "PushPin": "pin",
    "QuestionMark": "question",
    "QueueMusic": "apps_list",
    "Radio": "communication",
    "Refresh": "arrow_clockwise",
    "Remove": "subtract",
    "Repeat": "arrow_repeat_all",
    "RepeatOne": "arrow_repeat_1",
    "Replay": "arrow_counterclockwise",
    "Saved": "library",
    "Search": "search",
    "SearchOff": "search_info",
    "Security": "shield_checkmark",
    "Sensors": "live",
    "Settings": "settings",
    "SettingsBackupRestore": "arrow_reset",
    "Share": "share",
    "Shield": "shield",
    "Shuffle": "arrow_shuffle",
    "SkipNext": "next",
    "SkipPrevious": "previous",
    "SmartDisplay": "video",
    "Speed": "top_speed",
    "SportsEsports": "games",
    "SsidChart": "arrow_trending",
    "Star": "star",
    "Storage": "storage",
    "SwitchAccount": "person_swap",
    "Sync": "arrow_sync",
    "ThumbDown": "thumb_dislike",
    "Token": "ticket_diagonal",
    "Translate": "translate",
    "TrendingUp": "arrow_trending",
    "Tune": "options",
    "Tv": "tv",
    "Update": "arrow_clockwise",
    "Upgrade": "arrow_circle_up",
    "UploadFile": "document_arrow_up",
    "Verified": "checkmark_starburst",
    "Visibility": "eye",
    "VisibilityOff": "eye_off",
    "VolumeDown": "speaker_1",
    "VolumeMute": "speaker_0",
    "VolumeOff": "speaker_off",
    "VolumeUp": "speaker_2",
    "VpnKey": "key_multiple",
    "Warning": "warning",
    "Watch": "smartwatch",
}
# Rounded entries that upstream draws solid.
ROUNDED_FILLED = {"Favorite", "Lock", "LockOpen", "Mic", "Pause", "PlayArrow", "SkipNext", "SkipPrevious"}

# Android drawable -> (Fluent icon name, style). Logos and brand drawables are not listed.
DRAWABLES = {
    "ic_car_queue": ("apps_list", "filled"),
    "ic_notification_close": ("dismiss", "filled"),
    "ic_notification_heart": ("heart", "filled"),
    "ic_notification_heart_outline": ("heart", "regular"),
    "ic_notification_pause": ("pause", "filled"),
    "ic_notification_play": ("play", "filled"),
    "ic_notification_playlist_add": ("text_bullet_list_add", "filled"),
    "ic_notification_queue_add": ("add_square_multiple", "filled"),
    "ic_notification_radio": ("communication", "filled"),
    "ic_notification_repeat": ("arrow_repeat_all", "filled"),
    "ic_notification_repeat_off": ("arrow_repeat_all_off", "filled"),
    "ic_notification_repeat_one": ("arrow_repeat_1", "filled"),
    "ic_notification_shuffle_on": ("arrow_shuffle", "filled"),
    "ic_notification_skip_next": ("next", "filled"),
    "ic_notification_skip_previous": ("previous", "filled"),
    "ic_widget_heart_nav": ("heart", "filled"),
    "ic_widget_heart_outline_nav": ("heart", "regular"),
    "ic_widget_mic": ("mic", "filled"),
    "ic_widget_mic_active": ("mic_pulse", "filled"),
    "ic_widget_pause": ("pause", "filled"),
    "ic_widget_play": ("play", "filled"),
    "ic_widget_play_low": ("play", "filled"),
    "ic_widget_skip_next": ("next", "filled"),
    "ic_widget_skip_previous": ("previous", "filled"),
    "shortcut_library": ("library", "filled"),
    "shortcut_search": ("search", "filled"),
    "shuffle": ("arrow_shuffle", "regular"),
    "warning": ("warning", "filled"),
}

ENTRY_RE = re.compile(
    r"^(?P<indent>[ \t]*)val (?P<prop>\w+): ImageVector by lazy \{\n"
    r"[ \t]*materialSymbol\(\n(?P<args>.*?)\n[ \t]*\)\n(?P=indent)\}\n",
    re.MULTILINE | re.DOTALL,
)

KOTLIN_HEADER = """@file:Suppress("ktlint")

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Generated by scripts/fluent_icons.py. Fluent System Icons, (c) Microsoft Corporation, MIT License.
private fun fluentSymbol(
    name: String,
    vararg pathData: String,
    autoMirror: Boolean = false,
    fill: Color = Color.Black,
    defaultSize: Dp = 24.dp,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = defaultSize,
            defaultHeight = defaultSize,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).apply {
            pathData.forEach {
                addPath(pathData = PathParser().parsePathString(it).toNodes(), fill = SolidColor(fill))
            }
        }.build()

object FluentIcons {
"""


def svg_paths(icon: str, style: str) -> list[str]:
    """Return the path data of the 24 px variant, downloading it once."""
    name = f"{icon}_24_{style}.svg"
    cached = SVG_DIR / name
    if not cached.exists():
        try:
            with urllib.request.urlopen(URL + name, timeout=30) as response:
                data = response.read()
        except urllib.error.HTTPError as error:
            raise LookupError(f"{name}: HTTP {error.code}") from error
        SVG_DIR.mkdir(parents=True, exist_ok=True)
        cached.write_bytes(data)
    svg = ET.fromstring(cached.read_bytes())
    elements = list(svg.iter())[1:]
    if svg.get("viewBox") != "0 0 24 24" or any(
        not e.tag.endswith("}path") or e.get("fill-rule") or e.get("transform") for e in elements
    ):
        raise LookupError(f"{name}: unsupported SVG")
    return [e.get("d") for e in elements]


def rewrite_kotlin(warnings: list[str]) -> None:
    generated = ICON_DIR / "FluentIcons.kt"
    # Entries already pointing at FluentIcons are carried over from the previous run.
    entries: dict[str, str] = {}
    if generated.exists():
        for block in re.findall(r"^    val \w+: ImageVector by lazy \{\n.*?^    \}\n", generated.read_text("utf-8"), re.M | re.S):
            entries[block.split()[1].rstrip(":")] = block
    used: set[str] = set()

    for file in ICON_FILES:
        path = ICON_DIR / file
        source = path.read_text("utf-8")

        def replace(match: re.Match[str]) -> str:
            prop, args, indent = match["prop"], match["args"], match["indent"]
            style_name = re.search(r'name = "([^"]+)"', args)[1].split(".")[-2]
            icon = ICONS.get(prop)
            if icon is None:
                warnings.append(f"{file}: no Fluent icon for {prop}, Material kept")
                return match[0]
            style = "regular"
            if style_name in ("Filled", "SongStatus") or (style_name == "Rounded" and prop in ROUNDED_FILLED):
                style = "filled"
            if prop == "FavoriteBorder":
                style = "regular"
            extra = [line.strip() for line in args.splitlines() if re.match(r"\s*(autoMirror|fill|defaultSize) =", line)]
            key = "".join(part.title() for part in icon.split("_")) + style.title()
            if "autoMirror = true," in extra:
                key += "Mirrored"
            if style_name == "SongStatus":
                key += "Status"
            try:
                paths = svg_paths(icon, style)
            except LookupError as error:
                warnings.append(f"{file}: {prop}: {error}, Material kept")
                return match[0]
            body = "".join(f'            "{d}",\n' for d in paths) + "".join(f"            {line}\n" for line in extra)
            entries[key] = (
                f"    val {key}: ImageVector by lazy {{\n        fluentSymbol(\n"
                f'            "Fluent.{key}",\n{body}        )\n    }}\n'
            )
            return f"{indent}val {prop}: ImageVector get() = FluentIcons.{key}\n"

        updated = ENTRY_RE.sub(replace, source)
        used.update(re.findall(r"get\(\) = FluentIcons\.(\w+)", updated))
        if updated != source:
            path.write_text(updated, "utf-8", newline="\n")

    missing = used - entries.keys()
    if missing:
        raise SystemExit(f"FluentIcons.kt lost {sorted(missing)}: restore the icon files from upstream and rerun")
    body = "\n".join(entries[key] for key in sorted(used))
    generated.write_text(KOTLIN_HEADER + body + "}\n", "utf-8", newline="\n")


def rewrite_drawables(warnings: list[str]) -> None:
    for drawable, (icon, style) in DRAWABLES.items():
        path = DRAWABLE_DIR / f"{drawable}.xml"
        source = path.read_text("utf-8")
        colors = re.findall(r'android:fillColor="([^"]+)"', source)
        if len(colors) != 1 or source.count("<path") != 1 or "strokeColor" in source:
            warnings.append(f"{drawable}.xml: unexpected layout, left unchanged")
            continue
        try:
            paths = svg_paths(icon, style)
        except LookupError as error:
            warnings.append(f"{drawable}.xml: {error}, left unchanged")
            continue
        root_end = source.index(">", source.index("<vector")) + 1
        header = re.sub(r'(android:viewport(?:Width|Height))="[^"]+"', r'\1="24"', source[:root_end])
        body = "".join(
            f'\n    <path\n        android:fillColor="{colors[0]}"\n        android:pathData="{d}" />' for d in paths
        )
        updated = f"{header}{body}\n</vector>\n"
        if updated != source:
            path.write_text(updated, "utf-8", newline="\n")


def main() -> None:
    warnings: list[str] = []
    rewrite_kotlin(warnings)
    rewrite_drawables(warnings)
    for warning in warnings:
        print(f"warning: {warning}")


if __name__ == "__main__":
    main()
