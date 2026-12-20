/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Colors of Subzero's Quetta-style browser chrome (tab strip + toolbar).
 *
 * - The toolbar is the darkest surface (black on dark themes).
 * - The address bar is a rounded pill one step lighter.
 * - The tab strip above it is lighter still; the selected tab takes the toolbar color so it merges into it.
 */
object SubzeroChrome {
    private const val STRIP_TINT = 0.07f

    /** Background of the toolbar and of the selected tab in the tab strip. */
    val ColorScheme.subzeroToolbarColor: Color
        get() = surfaceContainerLowest

    /** Background of the address bar pill. */
    val ColorScheme.subzeroAddressBarColor: Color
        get() = surfaceContainerHigh

    /** Background of the tab strip. */
    val ColorScheme.subzeroTabStripColor: Color
        get() = lerp(surfaceContainerHigh, onSurface, STRIP_TINT)

    /** Returns [base] with the toolbar surfaces swapped for Subzero's chrome colors. */
    fun toolbarColorScheme(base: ColorScheme): ColorScheme =
        base.copy(
            surface = base.subzeroToolbarColor,
            surfaceContainerHighest = base.subzeroAddressBarColor,
        )

    /** [toolbarColorScheme] applied to the current [MaterialTheme]. */
    @Composable
    @ReadOnlyComposable
    fun toolbarColorScheme(): ColorScheme = toolbarColorScheme(MaterialTheme.colorScheme)
}
