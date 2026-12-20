package com.metrolist.shared.demo

import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.music_service_deezer
import com.metrolist.shared.generated.resources.music_service_soundcloud
import com.metrolist.shared.generated.resources.music_service_spotify
import com.metrolist.shared.generated.resources.music_service_vk
import com.metrolist.shared.generated.resources.music_service_yandex
import com.metrolist.shared.generated.resources.music_service_youtube
import com.metrolist.shared.settings.Settings
import org.jetbrains.compose.resources.StringResource

/** Design preview of other streaming services. Set to false to hide every stub at once. */
const val DEMO_SERVICES = true

enum class MusicService(
    val title: StringResource,
) {
    YOUTUBE(Res.string.music_service_youtube),
    SOUNDCLOUD(Res.string.music_service_soundcloud),
    SPOTIFY(Res.string.music_service_spotify),
    DEEZER(Res.string.music_service_deezer),
    YANDEX(Res.string.music_service_yandex),
    VK(Res.string.music_service_vk),
}

/** The services chosen for search, never empty. */
fun selectedSearchServices(): List<MusicService> {
    if (!DEMO_SERVICES) return listOf(MusicService.YOUTUBE)
    val stored =
        Settings.shared.searchServices
            .split(',')
            .toSet()
    return MusicService.entries.filter { it.name in stored }.ifEmpty { listOf(MusicService.YOUTUBE) }
}

fun toggleSearchService(service: MusicService) {
    val selected = selectedSearchServices()
    val updated = if (service in selected) selected - service else selected + service
    if (updated.isNotEmpty()) Settings.shared.searchServices = updated.joinToString(",") { it.name }
}

internal enum class DemoKind { TRACK, ALBUM, ARTIST, PLAYLIST }

internal data class DemoResult(
    val kind: DemoKind,
    val title: String,
    val subtitle: String? = null,
)

internal enum class DemoSync { RECENT, IN_PROGRESS, SIGNED_OUT }

internal data class DemoPlaylist(
    val title: String,
    val sync: DemoSync,
    val minutesAgo: Int = 0,
)

// Everything below is invented. No real artists, covers or network requests.
internal val demoResults =
    listOf(
        DemoResult(DemoKind.TRACK, "Glass Harbor", "The Paper Comets"),
        DemoResult(DemoKind.TRACK, "Northbound Static", "Mira Holloway"),
        DemoResult(DemoKind.ALBUM, "Quiet Machines", "The Paper Comets"),
        DemoResult(DemoKind.ARTIST, "Velvet Orchard"),
        DemoResult(DemoKind.PLAYLIST, "Rainy Window Mix"),
    )

internal val demoPlaylists =
    mapOf(
        MusicService.SOUNDCLOUD to
            listOf(
                DemoPlaylist("Basement Loops", DemoSync.RECENT, 5),
                DemoPlaylist("Late Tram", DemoSync.RECENT, 12),
            ),
        MusicService.SPOTIFY to
            listOf(
                DemoPlaylist("Morning Kettle", DemoSync.IN_PROGRESS),
                DemoPlaylist("Deep Focus Fog", DemoSync.RECENT, 5),
            ),
        MusicService.DEEZER to listOf(DemoPlaylist("Paper Lanterns", DemoSync.SIGNED_OUT)),
        MusicService.YANDEX to
            listOf(
                DemoPlaylist("Long Road Home", DemoSync.RECENT, 30),
                DemoPlaylist("Snowed In", DemoSync.RECENT, 30),
            ),
        MusicService.VK to listOf(DemoPlaylist("Rooftop Evenings", DemoSync.SIGNED_OUT)),
    )
