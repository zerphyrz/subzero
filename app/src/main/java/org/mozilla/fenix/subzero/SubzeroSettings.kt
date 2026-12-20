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
    fun backgroundFor(isPrivate: Boolean) =
        if (isPrivate && !privateUsesNormalTheme) privateBackground else background

    companion object {
        private const val FILE = "subzero_preferences"
        private const val KEY_ACCENT = "accent"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_PRIVATE_CUSTOM_ACCENT = "private_custom_accent"
        private const val KEY_BACKGROUND = "background"
        private const val KEY_PRIVATE_SAME = "private_same_as_normal"
        private const val KEY_PRIVATE_ACCENT = "private_accent"
        private const val KEY_PRIVATE_BACKGROUND = "private_background"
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
