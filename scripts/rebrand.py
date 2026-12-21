#!/usr/bin/env python3
"""Reapply the Oto name and identifiers. Safe to run again after merging upstream."""

import re
import runpy
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
NAME = "Oto"
APP_ID = "io.github.auren0.oto"
# The GitHub repository and the desktop data folders keep the names they had before the app became Oto. Renaming the
# folders would hide existing databases, settings and downloads; the repository is renamed on GitHub, not here.
REPO = "auren0/Symphon"
DATA_DIR = "symphon"
DATA_DIR_TITLE = "Symphon"
PREVIOUS_NAME = "Symphon"

# Strings that talk about upstream Metrolist itself and keep its name.
KEPT_STRINGS = {
    "credits_creator",
    "support_prompt_message",
    "classic_recommendations_desc",
    "classic_recommendations_desc_desktop",
}
ELEMENT = re.compile(r"(<(string|item)\b([^>]*)>)(.*?)(</\2>)", re.DOTALL)
BRAND = re.compile(rf"Metrolist(?!Group)|{PREVIOUS_NAME}")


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


# Upstream icon files that no code in the fork uses any more.
OBSOLETE_ICON_FILES = ["shared/src/commonMain/composeResources/drawable/logo_foreground.xml"]


def apply_icons():
    """Copy the icons built by branding/make_icons.py over the upstream ones."""
    overlay = ROOT / "branding" / "overlay"
    for source in sorted(overlay.rglob("*")):
        if not source.is_file():
            continue
        target = ROOT / source.relative_to(overlay)
        data = source.read_bytes()
        current = target.read_bytes() if target.exists() else None
        # Git may check text icons out with CRLF line endings.
        if current is not None and source.suffix in {".xml", ".svg"}:
            current = current.replace(b"\r\n", b"\n")
        if current != data:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
            print(target.relative_to(ROOT).as_posix())

    # The Oto icons are bitmaps. A vector of the same name would clash with them, so it goes.
    res = ROOT / "androidApp/src/main/res"
    for source in sorted((overlay / "androidApp/src/main/res/drawable-nodpi").glob("*")):
        stale = res / "drawable" / f"{source.stem}.xml"
        if stale.exists():
            stale.unlink()
            print(stale.relative_to(ROOT).as_posix(), "(removed)")
    for relative in OBSOLETE_ICON_FILES:
        if (ROOT / relative).exists():
            (ROOT / relative).unlink()
            print(relative, "(removed)")

    # Upstream adds alternate launcher icons from time to time.
    for pattern in (
        "iosApp/Assets.xcassets/*.appiconset/AppIcon.png",
        "androidApp/src/main/res/drawable*/app_icon_*_foreground.*",
    ):
        for path in ROOT.glob(pattern):
            relative = path.relative_to(ROOT)
            # Adaptive foregrounds that only inset another drawable carry no artwork.
            if path.suffix == ".xml" and b"<inset" in path.read_bytes():
                continue
            if not (overlay / relative).exists():
                print(f"WARNING: {relative.as_posix()}: add it to branding/make_icons.py")


def main():
    rename_strings()
    apply_icons()

    # Separate data folders, so that the fork never shares files with an installed Metrolist.
    rename_patterns(
        ["desktopApp/src/jvmMain", "shared/src/desktopMain"],
        [
            (r'"metrolist/', f'"{DATA_DIR}/'),
            (r'(?<!MetrolistGroup)(["/])Metrolist/', rf"\g<1>{DATA_DIR_TITLE}/"),
            (r'Application Support/Metrolist"', f'Application Support/{DATA_DIR_TITLE}"'),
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

    def data_dir(*values):
        return [(value, value.replace("Metrolist", DATA_DIR_TITLE).replace("metrolist", DATA_DIR)) for value in values]

    literals = {
        "androidApp/src/main/res/values/colors.xml": [
            ('name="ic_launcher_background">#111111<', 'name="ic_launcher_background">#EFE6D6<'),
        ],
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
        f"{desktop}/utils/DesktopSingleInstance.kt": data_dir('resolve("metrolist")', 'identifier = "metrolist"'),
        f"{desktop}/storage/SongCacheManager.kt": data_dir('"metrolist",'),
        f"{desktop}/history/HistoryRepository.kt": data_dir('".metrolist/history.db"'),
        # The keychain entries hold the key that decrypts saved settings; a new name would lose them.
        f"{jvm}/settings/PlatformSettings.desktop.kt": data_dir(
            'APP_DIR_NAME = "metrolist"',
            '"com.metrolist.desktop.encryption-key-v1"',
            'MAC_LEGACY_KEYCHAIN_SERVICE = "com.metrolist.desktop"',
        ),
        f"{jvm}/storage/DesktopAnimatedArtworkCache.kt": data_dir('"Metrolist",', 'Application Support/Metrolist")'),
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
        "desktopApp/build.gradle.kts": [
            ('packageName = "Metrolist"', f'packageName = "{NAME}"'),
            ('description = "Metrolist"', f'description = "{NAME}"'),
            ('dockName = "Metrolist"', f'dockName = "{NAME}"'),
            ('bundleID = "com.metrolist.desktop"', f'bundleID = "{APP_ID}"'),
        ],
        "desktopApp/src/desktopMain/resources/nucleus/nucleus-app.properties": [
            ("app.aumid=Metrolist.Desktop", f"app.aumid={NAME}.Desktop"),
            ("linux.desktop.entry.id=Metrolist", f"linux.desktop.entry.id={NAME}"),
        ],
    }
    for file, pairs in literals.items():
        replace_literals(file, pairs)

    # Upstream merges bring back Material glyphs.
    runpy.run_path(str(Path(__file__).with_name("fluent_icons.py")), run_name="__main__")


if __name__ == "__main__":
    main()
