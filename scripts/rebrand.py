#!/usr/bin/env python3
"""Reapply the Symphon name and identifiers. Safe to run again after merging upstream."""

import re
import runpy
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
NAME = "Symphon"
APP_ID = "io.github.auren0.symphon"
REPO = "auren0/Symphon"

# Strings that talk about upstream Metrolist itself and keep its name.
KEPT_STRINGS = {
    "credits_creator",
    "support_prompt_message",
    "classic_recommendations_desc",
    "classic_recommendations_desc_desktop",
}
ELEMENT = re.compile(r"(<(string|item)\b([^>]*)>)(.*?)(</\2>)", re.DOTALL)
BRAND = re.compile(r"Metrolist(?!Group)")


def read(path):
    return path.read_bytes().decode("utf-8")


def write(path, before, after):
    if before != after:
        path.write_bytes(after.encode("utf-8"))
        print(path.relative_to(ROOT).as_posix())


def rename_strings():
    for path in ROOT.glob("shared/src/commonMain/composeResources/values*/strings.xml"):

        def replace(match):
            key = re.search(r'name="([^"]+)"', match[3])
            if key and key[1] in KEPT_STRINGS:
                return match[0]
            return match[1] + BRAND.sub(NAME, match[4]) + match[5]

        text = read(path)
        write(path, text, ELEMENT.sub(replace, text))


def rename_patterns(folders, patterns):
    for folder in folders:
        for path in (ROOT / folder).rglob("*"):
            if path.suffix not in {".kt", ".xml"}:
                continue
            text = before = read(path)
            for pattern, replacement in patterns:
                text = re.sub(pattern, replacement, text)
            write(path, before, text)


def replace_literals(file, pairs):
    path = ROOT / file
    text = before = read(path)
    for old, new in pairs:
        if old in text:
            text = text.replace(old, new)
        elif new not in text:
            print(f"WARNING: {file}: not found: {old}")
    write(path, before, text)


def main():
    rename_strings()

    # Separate data folders, so that the fork never shares files with an installed Metrolist.
    rename_patterns(
        ["desktopApp/src/jvmMain", "shared/src/desktopMain"],
        [
            (r'"metrolist/', f'"{NAME.lower()}/'),
            (r'(?<!MetrolistGroup)(["/])Metrolist/', rf"\g<1>{NAME}/"),
            (r'Application Support/Metrolist"', f'Application Support/{NAME}"'),
        ],
    )
    rename_patterns(
        ["androidApp/src/main"],
        [
            (r"com\.metrolist\.music\.(action|widget|recognizer|crash)\b", rf"{APP_ID}.\1"),
            (r'(["/])Metrolist/(Cache|Downloads)', rf"\g<1>{NAME}/\2"),
        ],
    )

    android = "androidApp/src/main/kotlin/com/metrolist/android"
    desktop = "desktopApp/src/jvmMain/kotlin/com/metrolist/desktop"
    jvm = "shared/src/desktopMain/kotlin/com/metrolist/shared"
    common = "shared/src/commonMain/kotlin/com/metrolist/shared"

    def quoted(*values):
        return [(value, value.replace("Metrolist", NAME).replace("metrolist", NAME.lower())) for value in values]

    literals = {
        "androidApp/build.gradle.kts": [('applicationId = "com.metrolist.music"', f'applicationId = "{APP_ID}"')],
        f"{android}/utils/ArtistPhotoSaver.kt": quoted('RELATIVE_DIR = "Metrolist"'),
        f"{android}/playback/AndroidPlayerPlatformServices.kt": quoted('newPlainText("Metrolist"'),
        f"{android}/ui/menu/SongMenu.kt": quoted('newPlainText("Metrolist"'),
        f"{desktop}/Main.kt": quoted(
            '"Metrolist cannot initialize',
            'then restart Metrolist."',
            '"Metrolist startup error"',
            '"Metrolist Debug" else "Metrolist"',
        ),
        f"{desktop}/utils/ComposeTrayManager.kt": quoted('?: "Metrolist"'),
        f"{desktop}/utils/DesktopSingleInstance.kt": quoted('resolve("metrolist")', 'identifier = "metrolist"'),
        f"{desktop}/storage/SongCacheManager.kt": quoted('"metrolist",'),
        f"{desktop}/history/HistoryRepository.kt": quoted('".metrolist/history.db"'),
        f"{jvm}/settings/PlatformSettings.desktop.kt": quoted(
            'APP_DIR_NAME = "metrolist"',
            '"com.metrolist.desktop.encryption-key-v1"',
            'MAC_LEGACY_KEYCHAIN_SERVICE = "com.metrolist.desktop"',
        ),
        f"{jvm}/storage/DesktopAnimatedArtworkCache.kt": quoted('"Metrolist",', 'Application Support/Metrolist")'),
        f"{jvm}/playback/ffmpeg/PipeWireAudioSink.kt": quoted('"application.name" to "Metrolist"', '"Metrolist", properties'),
        f"{jvm}/discord/DiscordPlatform.desktop.kt": quoted('"Metrolist Desktop"'),
        f"{common}/cast/FcastSession.kt": quoted('"displayName", "Metrolist"', '"appName", "Metrolist"'),
        f"{common}/api/listenbrainz/ListenBrainz.kt": quoted('"submission_client", "Metrolist"'),
        f"{common}/api/lyrics/OpenRouterAuth.kt": quoted('"key_label", "Metrolist"'),
        f"{common}/api/lyrics/AiModelCatalog.kt": quoted('"X-Title", "Metrolist"'),
        f"{common}/api/lyrics/LyricsTranslationClient.kt": quoted('"X-Title", "Metrolist"'),
        f"{common}/api/teal/TealFm.kt": [('"com.metrolist.music/', f'"{APP_ID}/')],
        f"{common}/discord/DiscordDefaults.kt": [
            ('"Visit Metrolist"', f'"Visit {NAME}"'),
            ("github.com/MetrolistGroup/Metrolist", f"github.com/{REPO}"),
        ],
        f"{common}/settings/Settings.kt": [
            ('"Visit Metrolist"', f'"Visit {NAME}"'),
            ('discordButton2Url by preference("https://github.com/MetrolistGroup/Metrolist")',
             f'discordButton2Url by preference("https://github.com/{REPO}")'),
        ],
        # Update checks must never offer an upstream build.
        f"{android}/update/AppUpdateManager.kt": [("repos/MetrolistGroup/Metrolist", f"repos/{REPO}")],
        f"{desktop}/update/DesktopUpdateManager.kt": [
            ("repos/MetrolistGroup/Metrolist", f"repos/{REPO}"),
            ("github.com/MetrolistGroup/Metrolist/releases", f"github.com/{REPO}/releases"),
        ],
        f"{common}/update/LatestRelease.kt": [("repos/MetrolistGroup/Metrolist", f"repos/{REPO}")],
    }
    for file, pairs in literals.items():
        replace_literals(file, pairs)

    # Upstream merges bring back Material glyphs.
    runpy.run_path(str(Path(__file__).with_name("fluent_icons.py")), run_name="__main__")


if __name__ == "__main__":
    main()
