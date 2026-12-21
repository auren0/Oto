<div style="display: flex; gap: 1rem;">
  <img src="androidApp/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Oto app icon" width="192" height="192" />
  <div>
      <h1>Oto</h1>
      <h3>A YouTube Music client for Android and Windows, forked from Metrolist</h3>
  </div>
</div>

<br>

Oto is a fork of [Metrolist](https://github.com/MetrolistGroup/Metrolist) by MetrolistGroup and its contributors, licensed under [GPL-3.0](LICENSE). Oto is an independent project. It is not affiliated with, endorsed by or supported by the original Metrolist project, and it has no connection to YouTube or Google.

> [!WARNING]
> <details>
>   <summary>Using Oto to access YouTube Music may violate YouTube's Terms of Service.</summary>
>   <p>You use Oto at your own risk and are solely responsible for any consequences. The contributors are not liable for damages, claims or actions against your account.</p>
> </details>
>
> YouTube Music is region-restricted. If the service is unavailable in your region, you need a VPN or proxy in a supported region.

## What differs from Metrolist

Oto keeps the Metrolist code base and adds its own changes on top:

- **Reset recommendations.** A setting in Privacy clears the local personalization data and search history and reloads the home page.
- **Volume limiter.** A playback setting caps the output level. Normalization can only lower the volume, and the volume returns when you unmute.
- **New look and motion.** Shared animations for chips, lists, library and home content, snackbars you can close with a button or a swipe, and one side margin across screens.
- **Fluent icons.** Material glyphs are replaced with [Fluent System Icons](https://github.com/microsoft/fluentui-system-icons) (MIT) in the app, the notification, the widget and the shortcuts.
- **Reworked library.** Quick access tiles in an even grid, type filters, and a screen that keeps its previous content while a filter reloads.
- **Playlist covers.** A local playlist shows the cover of its first track. You can also pick your own photo for it from its menu and remove it again. Automatic collections draw their covers from the theme.
- **New name and icon.** The app is called Oto, uses the application ID `io.github.auren0.oto`, has its own data folders and checks for updates in this repository.

Everything else, such as YouTube Music playback, the player, lyrics and the Android and desktop apps, comes from Metrolist. Integrations that need the original project's credentials are switched off in Oto: Last.fm scrobbling, Discord Rich Presence and Sentry crash reports.

## Screenshots

### Android

| Home | Library | Player |
| :---: | :---: | :---: |
| <img src="assets/screenshots/android-home.png" alt="Oto on Android: Home" width="250" /> | <img src="assets/screenshots/android-library.png" alt="Oto on Android: Library" width="250" /> | <img src="assets/screenshots/android-player.png" alt="Oto on Android: Player" width="250" /> |

| Search | Queue | Settings |
| :---: | :---: | :---: |
| <img src="assets/screenshots/android-search.png" alt="Oto on Android: Search" width="250" /> | <img src="assets/screenshots/android-queue.png" alt="Oto on Android: Queue" width="250" /> | <img src="assets/screenshots/android-settings.png" alt="Oto on Android: Settings" width="250" /> |

### Windows

| Home | Library |
| :---: | :---: |
| <img src="assets/screenshots/desktop-home.png" alt="Oto on Windows: Home" width="400" /> | <img src="assets/screenshots/desktop-library.png" alt="Oto on Windows: Library" width="400" /> |

| Player | Settings |
| :---: | :---: |
| <img src="assets/screenshots/desktop-player.png" alt="Oto on Windows: Player" width="400" /> | <img src="assets/screenshots/desktop-settings.png" alt="Oto on Windows: Settings" width="400" /> |

## Download

Builds of Oto are published at **[github.com/auren0/Oto/releases](https://github.com/auren0/Oto/releases)**. These are Oto builds, not Metrolist builds. Do not use the Metrolist download links, store pages or package repositories to get Oto.

Each release contains:

| File | Platform |
| --- | --- |
| `Oto-<version>-android-arm64-v8a.apk` | Android 7+, 64-bit ARM (most phones) |
| `Oto-<version>-android-armeabi-v7a.apk` | Android 7+, 32-bit ARM |
| `Oto-<version>-android-x86_64.apk` | Android 7+, x86-64 (emulators, some tablets) |
| `Oto-<version>-android-x86.apk` | Android 7+, x86 |
| `Oto-<version>-windows-x64.zip` | Windows 10+, 64-bit, portable: unpack and run `Oto.exe` |
| `SHA256SUMS.txt` | SHA-256 checksums of the files above |

Pick the APK for your device's ABI. If you are not sure, use `arm64-v8a`. Compare a download with `SHA256SUMS.txt` before you install it.

## Build from source

Setup, build commands and the code map are in [docs/development.md](docs/development.md). Contributions are welcome through [Issues and pull requests in auren0/Oto](https://github.com/auren0/Oto/issues).

## Support

For problems and questions about Oto, open an issue in [auren0/Oto](https://github.com/auren0/Oto/issues).

## License

Oto is free software under the [GNU General Public License v3.0](LICENSE). The original copyright and authorship notices of Metrolist are kept in the source files and in the app's About screen.

## Based on Metrolist

Based on [Metrolist](https://github.com/MetrolistGroup/Metrolist) by MetrolistGroup and its contributors. See the [original contributors](https://github.com/MetrolistGroup/Metrolist/graphs/contributors).

Metrolist builds on projects such as [MusicRecognizer](https://github.com/aleksey-saenko/MusicRecognizer) (Shazam music recognition), [InnerTubeX](https://github.com/MetrolistGroup/innertubex) (YouTube streaming engine) and [metroserver](https://github.com/MetrolistGroup/metroserver) (Listen Together backend).

### Original project links

The links below belong to the author and community of the original Metrolist project. They are **not** Oto's channels. Do not post questions about Oto there.

- Metrolist FAQ: <https://metrolist.cc/#faq>
- Metrolist Discord: <https://dsc.gg/metrolist>
- Metrolist Telegram: <https://t.me/metrolistapp>
- Metrolist translations (Crowdin): <https://crowdin.com/project/metrolist>
- Donations to the original authors: [nyxiereal](https://github.com/sponsors/nyxiereal), [Mo Agamy on Buy Me a Coffee](https://www.buymeacoffee.com/mostafaalagamy), [l6t9](https://github.com/sponsors/l6t9), [adrielggmotion](https://github.com/sponsors/adrielggmotion)

> [!WARNING]
> <h2>Legal disclaimer</h2>
> <p>This project is not affiliated with, funded, authorized or endorsed by YouTube, Google LLC, or their affiliates and subsidiaries.</p>
>
> <p>All trademarks, service marks, and intellectual property rights referenced in this project belong to their respective owners.</p>
