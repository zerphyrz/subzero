/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import mozilla.components.compose.browser.toolbar.ActionContainer
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarStore
import mozilla.components.lib.state.ext.observeAsComposableState

private const val WIDE_SCREEN_DP = 600

/**
 * Quetta keeps its navigation and browser buttons next to the address bar while you type in it.
 *
 * The android-components toolbar swaps to a full-width edit field when editing; on wide screens this wraps it
 * with the same browser actions the display toolbar shows, so only the address pill changes.
 *
 * @param store The toolbar store whose actions to show.
 * @param toolbar The toolbar itself.
 */
@Composable
fun SubzeroEditingToolbar(
    store: BrowserToolbarStore,
    toolbar: @Composable () -> Unit,
) {
    val state = store.observeAsComposableState { it }.value
    val isWide = LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_DP

    if (!state.isEditMode() || !isWide) {
        toolbar()
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionContainer(
            actions = state.displayState.browserActionsStart,
            onInteraction = { store.dispatch(it) },
            modifier = Modifier.padding(start = 4.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            toolbar()
        }
        ActionContainer(
            actions = state.displayState.browserActionsEnd,
            onInteraction = { store.dispatch(it) },
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}
