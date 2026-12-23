/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Subzero's own preferences: look & feel customization and the ad blocker switch.
 *
 * Stored in their own small preferences file so they're cheap to read from anywhere,
 * including the Compose theme on every composition.
 */
class SubzeroSettings private constructor(private val prefs: SharedPreferences) {

    /** Accent color used for buttons, switches, links, highlights. */
    var accent: SubzeroAccent
        get() = SubzeroAccent.fromKey(prefs.getString(KEY_ACCENT, null))
        set(value) = prefs.edit { putString(KEY_ACCENT, value.key) }

    /** Custom accent color (ARGB) chosen with the color picker, or null when a preset [accent] is used. */
    var customAccent: Long?
        get() = if (prefs.contains(KEY_CUSTOM_ACCENT)) prefs.getLong(KEY_CUSTOM_ACCENT, 0L) else null
        set(value) = prefs.edit { if (value == null) remove(KEY_CUSTOM_ACCENT) else putLong(KEY_CUSTOM_ACCENT, value) }

    /** Background / surface style used while the dark theme is active. */
    var background: SubzeroBackground
        get() = SubzeroBackground.fromKey(prefs.getString(KEY_BACKGROUND, null))
        set(value) = prefs.edit { putString(KEY_BACKGROUND, value.key) }

    /**
     * When true, private (incognito) tabs use exactly the same theme as normal tabs
     * (accent + background). When false, private tabs use [privateAccent] on the
     * [privateBackground] so they are easy to tell apart.
     */
    var privateUsesNormalTheme: Boolean
        get() = prefs.getBoolean(KEY_PRIVATE_SAME, true)
        set(value) = prefs.edit { putBoolean(KEY_PRIVATE_SAME, value) }

    /** Accent used in private tabs when [privateUsesNormalTheme] is off. */
    var privateAccent: SubzeroAccent
        get() = SubzeroAccent.fromKey(prefs.getString(KEY_PRIVATE_ACCENT, SubzeroAccent.PURPLE.key))
        set(value) = prefs.edit { putString(KEY_PRIVATE_ACCENT, value.key) }

    /** Custom accent for private tabs, or null when the preset [privateAccent] is used. */
    var privateCustomAccent: Long?
        get() = if (prefs.contains(KEY_PRIVATE_CUSTOM_ACCENT)) prefs.getLong(KEY_PRIVATE_CUSTOM_ACCENT, 0L) else null
        set(value) =
            prefs.edit {
                if (value == null) remove(KEY_PRIVATE_CUSTOM_ACCENT) else putLong(KEY_PRIVATE_CUSTOM_ACCENT, value)
            }

    /** Background used in private tabs when [privateUsesNormalTheme] is off. */
    var privateBackground: SubzeroBackground
        get() = SubzeroBackground.fromKey(prefs.getString(KEY_PRIVATE_BACKGROUND, SubzeroBackground.PLUM.key))
        set(value) = prefs.edit { putString(KEY_PRIVATE_BACKGROUND, value.key) }

    /** Custom dark background color (ARGB) from the color picker, or null when a preset [background] is used. */
    var customBackground: Long?
        get() = if (prefs.contains(KEY_CUSTOM_BACKGROUND)) prefs.getLong(KEY_CUSTOM_BACKGROUND, 0L) else null
        set(value) =
            prefs.edit { if (value == null) remove(KEY_CUSTOM_BACKGROUND) else putLong(KEY_CUSTOM_BACKGROUND, value) }

    /** Custom background for private tabs, or null when the preset [privateBackground] is used. */
    var privateCustomBackground: Long?
        get() = if (prefs.contains(KEY_PRIVATE_CUSTOM_BACKGROUND)) prefs.getLong(KEY_PRIVATE_CUSTOM_BACKGROUND, 0L) else null
        set(value) =
            prefs.edit {
                if (value == null) remove(KEY_PRIVATE_CUSTOM_BACKGROUND) else putLong(KEY_PRIVATE_CUSTOM_BACKGROUND, value)
            }

    /** How round the tabs in the tab strip are. */
    var tabStyle: SubzeroTabStyle
        get() = SubzeroTabStyle.fromKey(prefs.getString(KEY_TAB_STYLE, null))
        set(value) = prefs.edit { putString(KEY_TAB_STYLE, value.key) }

    /** Whether the selected tab (and its curves) is tinted with the accent color. */
    var accentActiveTab: Boolean
        get() = prefs.getBoolean(KEY_ACCENT_ACTIVE_TAB, false)
        set(value) = prefs.edit { putBoolean(KEY_ACCENT_ACTIVE_TAB, value) }

    /** Animated backdrop drawn behind the start page. */
    var startBackdrop: SubzeroBackdrop
        get() = SubzeroBackdrop.fromKey(prefs.getString(KEY_START_BACKDROP, null))
        set(value) = prefs.edit { putString(KEY_START_BACKDROP, value.key) }

    /** Tab ids the user pinned in the tab strip. */
    var pinnedTabs: Set<String>
        get() = prefs.getStringSet(KEY_PINNED_TABS, emptySet()).orEmpty().toSet()
        set(value) = prefs.edit { putStringSet(KEY_PINNED_TABS, value) }

    /** Whether the built-in ad blocker is on. */
    var adBlockEnabled: Boolean
        get() = prefs.getBoolean(KEY_ADBLOCK, true)
        set(value) = prefs.edit { putBoolean(KEY_ADBLOCK, value) }

    /** Whether we already offered to install the content blocker extension once. */
    var adBlockBootstrapped: Boolean
        get() = prefs.getBoolean(KEY_ADBLOCK_BOOTSTRAPPED, false)
        set(value) = prefs.edit { putBoolean(KEY_ADBLOCK_BOOTSTRAPPED, value) }

    /** Bumped on every look & feel change, so open screens know to re-apply the theme. */
    var themeVersion: Int
        get() = prefs.getInt(KEY_THEME_VERSION, 0)
        set(value) = prefs.edit { putInt(KEY_THEME_VERSION, value) }

    /** The effective accent color (preset or custom) for the given browsing mode. */
    fun accentFor(isPrivate: Boolean): SubzeroAccentColor =
        if (isPrivate && !privateUsesNormalTheme) {
            SubzeroAccentColor.of(privateAccent, privateCustomAccent)
        } else {
            SubzeroAccentColor.of(accent, customAccent)
        }

    /** Background for the given browsing mode. */
    fun backgroundFor(isPrivate: Boolean): SubzeroBackgroundColors =
        if (isPrivate && !privateUsesNormalTheme) {
            SubzeroBackgroundColors.of(privateBackground, privateCustomBackground)
        } else {
            SubzeroBackgroundColors.of(background, customBackground)
        }

    companion object {
        private const val FILE = "subzero_preferences"
        private const val KEY_ACCENT = "accent"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_PRIVATE_CUSTOM_ACCENT = "private_custom_accent"
        private const val KEY_BACKGROUND = "background"
        private const val KEY_PRIVATE_SAME = "private_same_as_normal"
        private const val KEY_PRIVATE_ACCENT = "private_accent"
        private const val KEY_PRIVATE_BACKGROUND = "private_background"
        private const val KEY_CUSTOM_BACKGROUND = "custom_background"
        private const val KEY_PRIVATE_CUSTOM_BACKGROUND = "private_custom_background"
        private const val KEY_TAB_STYLE = "tab_style"
        private const val KEY_ACCENT_ACTIVE_TAB = "accent_active_tab"
        private const val KEY_START_BACKDROP = "start_backdrop"
        private const val KEY_PINNED_TABS = "pinned_tabs"
        private const val KEY_ADBLOCK = "adblock_enabled"
        private const val KEY_ADBLOCK_BOOTSTRAPPED = "adblock_bootstrapped"
        private const val KEY_THEME_VERSION = "theme_version"

        @Volatile private var instance: SubzeroSettings? = null

        /** Returns the process-wide instance. */
        fun get(context: Context): SubzeroSettings =
            instance
                ?: synchronized(this) {
                    instance
                        ?: SubzeroSettings(
                                context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                            )
                            .also { instance = it }
                }
    }
}

/** Shortcut to [SubzeroSettings.get]. */
val Context.subzero: SubzeroSettings
    get() = SubzeroSettings.get(this)

/** A resolved accent color: either one of the [SubzeroAccent] presets or a custom color. */
data class SubzeroAccentColor(val color: Long, val onColor: Long, val styleRes: Int) {
    companion object {
        private const val LUMINANCE_THRESHOLD = 0.55
        private const val DARK_ON_COLOR = 0xFF1A1A1AL
        private const val LIGHT_ON_COLOR = 0xFFFFFFFFL

        /** Resolves [custom] if set, otherwise [preset]. */
        fun of(preset: SubzeroAccent, custom: Long?): SubzeroAccentColor {
            if (custom == null) return SubzeroAccentColor(preset.color, preset.onColor, preset.styleRes)
            return SubzeroAccentColor(
                color = custom,
                onColor = if (luminance(custom) > LUMINANCE_THRESHOLD) DARK_ON_COLOR else LIGHT_ON_COLOR,
                // Classic (non-Compose) screens can only use the prebuilt styles, so they get the closest preset.
                styleRes = nearestPreset(custom).styleRes,
            )
        }

        private fun channels(argb: Long) =
            Triple(((argb shr 16) and 0xFF).toInt(), ((argb shr 8) and 0xFF).toInt(), (argb and 0xFF).toInt())

        private fun luminance(argb: Long): Double {
            val (r, g, b) = channels(argb)
            return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        }

        /** The preset closest to [argb], used where only prebuilt XML styles can be applied. */
        fun nearestPreset(argb: Long): SubzeroAccent {
            val (r, g, b) = channels(argb)
            return SubzeroAccent.entries.minBy { preset ->
                val (pr, pg, pb) = channels(preset.color)
                (r - pr) * (r - pr) + (g - pg) * (g - pg) + (b - pb) * (b - pb)
            }
        }
    }
}

/** Tab strip corner styles. */
enum class SubzeroTabStyle(val key: String, val label: String, val cornerDp: Int, val flareDp: Int) {
    SOFT("soft", "Soft", 12, 10),
    ROUND("round", "Round", 18, 12),
    SHARP("sharp", "Sharp", 4, 6),
    ;

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: SOFT
    }
}

/** Animated backdrops for the start page. */
enum class SubzeroBackdrop(val key: String, val label: String) {
    NONE("none", "None"),
    STARS("stars", "Starfield"),
    AURORA("aurora", "Aurora"),
    GLOW("glow", "Glow"),
    ;

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: NONE
    }
}

/** A resolved dark background: one of the [SubzeroBackground] presets or surfaces built from a custom color. */
@Suppress("LongParameterList")
data class SubzeroBackgroundColors(
    val background: Long,
    val lowest: Long,
    val low: Long,
    val container: Long,
    val high: Long,
    val highest: Long,
    val outlineVariant: Long,
    val styleRes: Int,
) {
    companion object {
        private const val CHANNEL = 0xFF
        private const val MAX_BASE_LIGHTNESS = 0.22f

        /** Resolves [custom] if set, otherwise [preset]. */
        fun of(preset: SubzeroBackground, custom: Long?): SubzeroBackgroundColors {
            if (custom == null) {
                return SubzeroBackgroundColors(
                    preset.background, preset.lowest, preset.low, preset.container,
                    preset.high, preset.highest, preset.outlineVariant, preset.styleRes,
                )
            }
            // Keep the background dark enough to read white text on, then lift it step by step for surfaces.
            val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(custom.toInt(), it) }
            hsv[2] = hsv[2].coerceAtMost(MAX_BASE_LIGHTNESS)
            val base = android.graphics.Color.HSVToColor(hsv).toLong() and 0xFFFFFFFFL
            return SubzeroBackgroundColors(
                background = base,
                lowest = mix(base, 0xFF000000L, 0.35f),
                low = mix(base, 0xFFFFFFFFL, 0.03f),
                container = mix(base, 0xFFFFFFFFL, 0.05f),
                high = mix(base, 0xFFFFFFFFL, 0.09f),
                highest = mix(base, 0xFFFFFFFFL, 0.14f),
                outlineVariant = mix(base, 0xFFFFFFFFL, 0.18f),
                styleRes = nearestPreset(base).styleRes,
            )
        }

        private fun mix(a: Long, b: Long, t: Float): Long {
            fun ch(c: Long, shift: Int) = ((c shr shift) and CHANNEL.toLong()).toInt()
            fun lerp(shift: Int) = (ch(a, shift) + (ch(b, shift) - ch(a, shift)) * t).toInt().coerceIn(0, CHANNEL)
            return 0xFF000000L or (lerp(16).toLong() shl 16) or (lerp(8).toLong() shl 8) or lerp(0).toLong()
        }

        private fun nearestPreset(argb: Long): SubzeroBackground {
            fun ch(c: Long, shift: Int) = ((c shr shift) and CHANNEL.toLong()).toInt()
            return SubzeroBackground.entries.minBy { p ->
                listOf(16, 8, 0).sumOf { (ch(argb, it) - ch(p.background, it)).let { d -> d * d } }
            }
        }
    }
}
