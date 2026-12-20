package com.metrolist.shared.ui.settings

import androidx.compose.ui.graphics.vector.ImageVector
import com.metrolist.shared.ui.icons.MetrolistIcons

/** The leading icon of a settings row, chosen by the item's id. Items added upstream get the generic one. */
internal fun settingsItemIcon(id: String): ImageVector = settingsIcons[id.substringBefore(':')] ?: MetrolistIcons.Outlined.Tune

private val settingsIcons: Map<String, ImageVector> by lazy {
    buildMap {
        fun use(
            icon: ImageVector,
            ids: String,
        ) = ids.split(' ').forEach { put(it, icon) }

        with(MetrolistIcons.Outlined) {
            // Appearance
            use(DarkMode, "themeMode")
            use(Image, "appIcon playerArtwork cropAlbumArt activeLyricsAboveArtwork artistBannerSource")
            use(Palette, "matugen materialYou themeColor dynamicTheme paletteStyle lyricsColor playerBackground miniPlayerBackground")
            use(AutoAwesome, "uiEnhancements metroEasterEgg expressiveMiniPlayerShapeMotion lyricsAnimation aiSetup")
            use(Edit, "fonts")
            use(Link, "showTrackService")
            use(FormatAlignCenter, "lyricsPosition activeLyricsPosition multilineSongTitles respectAgentPositioning")
            use(GridView, "libraryGridColumns appLayout")
            use(Refresh, "androidRefreshRate refreshPresence")
            use(Fullscreen, "densityScaleFactor immersivePlayer hideStatusBar")
            use(PhoneAndroid, "enableLandscapeScaling forceBottomNavBar haptics stopOnTaskClear keepScreenOnMode")
            use(Home, "defaultOpenTab showHomeTab homeSection")
            use(Search, "floatingSearch showSearchTab")
            use(
                Computer,
                "systemWindowFrame disableWaylandScaleFix minimizeToTrayOnClose desktopTrayToggleOnClick showTaskbarProgress pinMiniplayerOnHyprland",
            )
            use(PlayArrow, "playerStyle playerType showExpressiveMiniPlayerPlayPauseButton")
            use(MusicNote, "miniPlayerStyle miniPlayerType swipeThumbnail playerThumbnailStyle audioTrackPlaybackParams")
            use(SmartDisplay, "playVideosInMiniPlayer showPlayerVideoButton playerCanvasEnabled animatedCovers animatedCoverResolution")
            use(SmartDisplay, "canvasContentOrder appleMusicArtistVideos appleMusicArtistVideoResolution youtubeCanvasQuality")
            use(SmartDisplay, "musicVideoPlaybackEnabled musicVideoQuality hideVideoSongs hideNonMusicalVideos")
            use(LibraryMusic, "showLibraryTab")
            use(KeyboardArrowDown, "slimNavigation floatingNavigation floatingTopBar sliderStyle")
            use(AudioCapture, "voiceSearch")
            use(FastForward, "swipeToSong skipSilence skipSilenceInstant seekExtraSeconds autoSkipOnError varispeed sponsorBlockEnabled")
            use(Delete, "swipeToRemoveSong swipeToRemoveFromQueue clearSearchHistory clearFetchedLyrics")
            use(Cast, "showPlayerCastButton castEnabled")
            use(Tune, "playerActionsAtBottom roundedPlayButton monochromePlayerControls swapPlayerControls discordAdvancedMode")
            use(DarkMode, "disableAnimatedArtworkOnMobileData")
            use(Person, "appleMusicArtistImages artistIconSource")
            use(Star, "showExpressiveMiniPlayerSubscribeButton showMiniPlayerSubscribeButton showTop")
            use(FavoriteBorder, "showExpressiveMiniPlayerLikeButton showMiniPlayerLikeButton showLiked replaceSystemPreviousWithLike")
            use(Bookmark, "showExpressiveMiniPlayerPlaylistButton showMiniPlayerPlaylistButton preventDuplicates")
            use(Replay, "showExpressiveMiniPlayerPreviousButton resumeOnOpenMode resetRecommendations")
            use(FastForward, "showExpressiveMiniPlayerNextButton")
            use(Image, "expressiveMiniPlayerCookieArtwork expressiveMiniPlayerArtworkPlayback")
            use(InsertChart, "showExpressiveMiniPlayerProgress")

            // Content
            use(SwitchAccount, "switchYouTubeChannel")
            use(Language, "contentLanguage contentCountry appLanguage targetLanguage romanize cyrillicPerLine baseUrl")
            use(Block, "hideExplicit blockAiArtists skipSoundProofArtists blockedSongs blockedArtists blockedSong")
            use(Warning, "explicitOnly")
            use(
                History,
                "hideShortSongs minimumDuration pauseListenHistory historyPlaylists queueOfflineHistory pauseSearchHistory hideRecentSearches",
            )
            use(Podcasts, "hidePodcasts podcastSeekOnSkip")
            use(Block, "hidePlaylistRecommendations hiddenHomeItems hiddenItems hiddenHome hidden")
            use(Share, "songShareLink")
            use(Download, "showDownloaded autoDownloadOnLike autoDownloadSavedCollections autoDownloadPlaylistAdditions")
            use(UploadFile, "showUploaded")
            use(Storage, "showCached")

            // Playback
            use(Equalizer, "audioQuality audioNormalization loudnessLevel normalizationAttenuateOnly equalizer")
            use(Repeat, "crossfadeEnabled crossfadeGapless persistentQueue rememberShuffleRepeat autoLoadMore keepPausedOnSongChange")
            use(Shuffle, "legacyShuffle persistentShuffle classicRecommendations")
            use(Headphones, "playAlongsideOtherApps resumeOnBluetoothConnect pauseOnMute")

            // Lyrics
            use(Lyrics, "preferWordSyncedLyrics lyricsClickToSeek lyricsAutoScroll showLyricsOnPlayer lyricsAlwaysShowBackgroundLines")
            use(Lyrics, "lyricsActiveByRealTiming lyricsProgressiveBlur lyricsPlusLighter sources providerOrder globalLyricsOffset")
            use(Lyrics, "romanization romanizationLargerText showSecondaryLyrics syllableRomanization")
            use(Translate, "aiTranslation translationEnabled activationMode translationMode deepLFormality translationModel")
            use(Extension, "provider systemPrompt aiConnectionTest")
            use(VpnKey, "apiKey openRouterSignIn remoteApiNewToken remoteApiNewTokenDone")

            // Privacy, devices, integrations
            use(Shield, "blockScreenshots sentry")
            use(Adb, "diagnosticLogging remoteApiFailed discordError")
            use(Devices, "deviceConnectName deviceConnectThisDevice deviceConnectPeer deviceConnectOffline deviceConnectDirect")
            use(Devices, "deviceConnectPlaybackStatus deviceConnectNoDevices remoteApiClient")
            use(
                Link,
                "deviceConnectServerPort remoteApiPort remoteApiAddress remoteApiMcpAddress discordButton1Enabled discordButton2Enabled",
            )
            use(Security, "deviceConnectPermission remoteApiAllowNetwork")
            use(Refresh, "deviceConnectRetry deviceConnectRescan lastFmReauth")
            use(Close, "deviceConnectCancel")
            use(Info, "deviceConnectInfo empty")
            use(Api, "remoteApiMcpEnabled")
            use(AddLink, "remoteApiAddClient")
            use(Person, "discordLogin scrobbleLogin scrobbleLogout")
            use(Forum, "discordActivityType scrobbleService scrobbleProviderEnabled scrobbleNowPlaying")
            use(History, "lastFmDelay lastFmMinDuration lastFmMaxDelay")
        }
    }
}
