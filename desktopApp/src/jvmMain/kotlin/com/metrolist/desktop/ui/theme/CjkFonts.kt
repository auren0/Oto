/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import com.metrolist.desktop.utils.AppLogger
import com.metrolist.shared.settings.Settings
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.TypefaceFontProvider
import java.util.Locale
import kotlin.concurrent.thread

/**
 * Bundled Noto Sans CJK subsets (see scripts/subset_cjk_fonts.py), tried before the Windows fallback fonts.
 * The system font stays first in every family, so Latin and Cyrillic do not change, and rare characters
 * missing from the subsets still reach the system fallback.
 */
internal object CjkFonts {
    private const val ALIAS = "Oto CJK "
    private val weights = listOf(400, 500, 700)

    private val faces by lazy {
        listOf("SC", "JP", "KR").flatMap { script ->
            weights.mapNotNull { weight ->
                val path = "/fonts/cjk/NotoSans$script-$weight.ttf"
                val bytes = CjkFonts::class.java.getResourceAsStream(path)?.use { it.readBytes() }
                bytes?.let { FontMgr.default.makeFromData(Data.makeFromBytes(it)) }?.let { ALIAS + script to it }
            }
        }
    }
    private val provider by lazy {
        TypefaceFontProvider().also { provider ->
            faces.forEach { (alias, face) -> provider.registerTypeface(face, alias) }
        }
    }
    private var fallbackOrderInstalled = false

    /** Reads the fonts off the UI thread so the first composition does not wait for them. */
    fun preload() {
        thread(isDaemon = true, name = "oto-cjk-fonts") { val _ = runCatching { faces } }
    }

    fun register(
        resolver: FontFamily.Resolver,
        languages: List<Locale>,
    ): Boolean =
        runCatching {
            installFallbackOrder(scriptOrder(languages).map { ALIAS + it })
            val collection = paragraphFontCollection(resolver)
            collection.setDynamicFontManager(provider)
            collection.paragraphCache.reset()
        }.onFailure { AppLogger.info("CjkFonts", "Bundled CJK fonts are unavailable: $it") }.isSuccess

    fun covers(language: Locale): Boolean = language.language in setOf("ja", "ko", "zh") && !language.isTraditionalChinese

    // Han characters share code points, so the language decides whose glyph forms win. Without a CJK
    // language Chinese goes first: its subset has no kana, so Japanese lines still start in the JP font.
    private fun scriptOrder(languages: List<Locale>): List<String> =
        when (languages.firstOrNull { it.language in setOf("ja", "ko", "zh") }?.language) {
            "ja" -> listOf("JP", "SC", "KR")
            "ko" -> listOf("KR", "SC", "JP")
            else -> listOf("SC", "JP", "KR")
        }

    // Compose has no public way to add fallback families: preloaded fonts rank below the system ones, so the
    // names are appended to the generic families, which paragraphs try in order.
    private fun installFallbackOrder(aliases: List<String>) {
        if (fallbackOrderInstalled) return
        val getter =
            Class
                .forName("androidx.compose.ui.text.platform.PlatformFont_skikoKt")
                .getDeclaredMethod("getGenericFontFamiliesMapping")
                .apply { isAccessible = true }

        @Suppress("UNCHECKED_CAST")
        val families = getter.invoke(null) as MutableMap<String, List<String>>
        families.keys.toList().forEach { name -> families[name] = families.getValue(name) + aliases }
        fallbackOrderInstalled = true
    }

    // Internal in Compose, like the map above, so both are read reflectively and failures keep the system fonts.
    private fun paragraphFontCollection(resolver: FontFamily.Resolver): FontCollection =
        Class
            .forName("androidx.compose.ui.text.platform.SkiaParagraph_skikoKt")
            .getDeclaredMethod("resolveParagraphFontCollection", FontFamily.Resolver::class.java)
            .apply { isAccessible = true }
            .invoke(null, resolver) as FontCollection

    private val Locale.isTraditionalChinese: Boolean
        get() = language == "zh" && (script == "Hant" || (script.isEmpty() && country in setOf("TW", "HK", "MO")))
}

/** The family to use for the interface, with the bundled CJK fallbacks registered for this window. */
@Composable
internal fun rememberCjkFontFamily(
    systemFamily: FontFamily,
    languageTag: String,
): FontFamily {
    val resolver = LocalFontFamilyResolver.current
    val contentLanguage = Settings.shared.contentLanguage
    val language = Locale.forLanguageTag(languageTag)
    val registered =
        remember(resolver) {
            // Traditional Chinese keeps the system fonts: none of the bundled subsets draw it well.
            val languages = listOf(language, Locale.forLanguageTag(contentLanguage))
            languages.none { it.language == "zh" && !CjkFonts.covers(it) } && CjkFonts.register(resolver, languages)
        }
    // For CJK languages the system family is one font without fallbacks of its own, so it would hide the bundled ones.
    return if (registered && CjkFonts.covers(language)) FontFamily.Default else systemFamily
}
