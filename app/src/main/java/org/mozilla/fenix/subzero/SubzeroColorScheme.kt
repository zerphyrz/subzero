/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

private const val CONTAINER_ALPHA = 0.35f

/**
 * Applies the user's Subzero [accent] (and, in dark mode, [background]) on top of a base Material scheme.
 * Used by the Compose theme; the XML equivalent lives in res/values/subzero_styles.xml.
 */
fun subzeroColorScheme(
    base: ColorScheme,
    accent: SubzeroAccentColor,
    background: SubzeroBackgroundColors,
    isLight: Boolean,
): ColorScheme {
    val accentColor = Color(accent.color)
    val onAccent = Color(accent.onColor)

    val withAccent =
        base.copy(
            primary = accentColor,
            onPrimary = onAccent,
            inversePrimary = accentColor,
            tertiary = accentColor,
            onTertiary = onAccent,
            primaryContainer = accentColor.copy(alpha = CONTAINER_ALPHA).compositeOver(base.surface),
            secondaryContainer = accentColor.copy(alpha = CONTAINER_ALPHA).compositeOver(base.surface),
            surfaceTint = accentColor,
        )

    if (isLight) return withAccent

    val bg = Color(background.background)
    return withAccent.copy(
        background = bg,
        surface = bg,
        surfaceDim = Color(background.lowest),
        surfaceBright = Color(background.highest),
        surfaceVariant = Color(background.high),
        surfaceContainerLowest = Color(background.lowest),
        surfaceContainerLow = Color(background.low),
        surfaceContainer = Color(background.container),
        surfaceContainerHigh = Color(background.high),
        surfaceContainerHighest = Color(background.highest),
        outlineVariant = Color(background.outlineVariant),
        onBackground = Color.White,
        onSurface = Color.White,
        primaryContainer = accentColor.copy(alpha = CONTAINER_ALPHA).compositeOver(bg),
        secondaryContainer = accentColor.copy(alpha = CONTAINER_ALPHA).compositeOver(bg),
    )
}
