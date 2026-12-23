/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.content.Context
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mozilla.components.browser.state.selector.findTab
import mozilla.components.browser.state.selector.getNormalOrPrivateTabs
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.tabstray.data.TabGroupTheme

/**
 * Tabs the user pinned in the tab strip. Pinned tabs sit at the start of the strip and only show their icon.
 * Kept as Compose state so the strip updates as soon as a tab is pinned, and saved so pins survive restarts.
 */
object SubzeroPinnedTabs {
    private var loaded = false
    private val ids: SnapshotStateList<String> = mutableStateListOf()

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        ids.addAll(context.subzero.pinnedTabs)
        loaded = true
    }

    /** Whether the tab with [tabId] is pinned. Reading this in Compose observes changes. */
    fun isPinned(context: Context, tabId: String): Boolean {
        ensureLoaded(context)
        return tabId in ids
    }

    /** Pins or unpins [tabId]. */
    fun setPinned(context: Context, tabId: String, pinned: Boolean) {
        ensureLoaded(context)
        if (pinned && tabId !in ids) ids.add(tabId)
        if (!pinned) ids.remove(tabId)
        context.subzero.pinnedTabs = ids.toSet()
    }
}

/**
 * Calls [onLongPress] when the element is held without moving. The gesture is only observed, never consumed, so
 * a tap still selects the tab and long-press-then-drag still reorders it; [onDragAfterLongPress] fires when such a
 * drag starts, so a menu opened by the long press can get out of the way.
 */
fun Modifier.subzeroLongPress(onLongPress: () -> Unit, onDragAfterLongPress: () -> Unit): Modifier =
    pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val timedOut =
                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val change =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed || (change.position - down.position).getDistance() > slop) break
                    }
                } == null
            if (!timedOut) return@awaitEachGesture

            onLongPress()
            while (true) {
                val change =
                    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if ((change.position - down.position).getDistance() > slop) {
                    onDragAfterLongPress()
                    break
                }
            }
        }
    }

/**
 * Quetta-style tab menu shown when a tab in the tab strip is long-pressed.
 */
@Composable
@Suppress("LongMethod")
fun SubzeroTabContextMenu(
    expanded: Boolean,
    tabId: String,
    onDismiss: () -> Unit,
    onCloseTab: () -> Unit,
) {
    val context = LocalContext.current
    val components = context.components
    val scope = rememberCoroutineScope()
    val tab = components.core.store.state.findTab(tabId)
    val isPrivate = tab?.content?.private == true
    val isPinned = SubzeroPinnedTabs.isPinned(context, tabId)
    val media = tab?.mediaSessionState
    val colors = MaterialTheme.colorScheme

    DropdownMenu(
        expanded = expanded && tab != null,
        onDismissRequest = onDismiss,
        offset = DpOffset(0.dp, 6.dp),
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surfaceContainerHighest,
        modifier = Modifier.widthIn(min = 240.dp),
    ) {
        if (tab == null) return@DropdownMenu

        fun act(block: () -> Unit) = {
            onDismiss()
            block()
        }

        MenuEntry("New tab to the right", bold = true, onClick = act {
            val newId = components.useCases.fenixBrowserUseCases.addNewHomepageTab(private = isPrivate)
            components.useCases.tabsUseCases.moveTabs(listOf(newId), tabId, true)
        })
        if (!isPrivate && components.settings.tabGroupsEnabled) {
            MenuEntry("Add tab to new group", onClick = act {
                scope.launch {
                    val coordinator = components.tabDataCoordinator
                    val snapshot = coordinator.tabsSnapshot.filterNotNull().first()
                    coordinator.createTabGroup(
                        title = context.getString(R.string.create_tab_group_form_default_name, snapshot.tabGroups.size + 1),
                        theme = TabGroupTheme.default.toStorageValue(),
                        tabIds = listOf(tabId),
                        anchorTabId = tabId,
                    )
                }
            })
        }
        HorizontalDivider(color = colors.outlineVariant)

        MenuEntry("Duplicate", onClick = act { components.useCases.tabsUseCases.duplicateTab(tab) })
        MenuEntry(if (isPinned) "Unpin tab" else "Pin tab", onClick = act {
            val store = components.core.store.state
            val siblings = store.getNormalOrPrivateTabs(isPrivate).map { it.id }.filter { it != tabId }
            if (!isPinned) {
                // Pinned tabs live at the start of the strip, after any tab pinned earlier.
                val target = siblings.firstOrNull { !SubzeroPinnedTabs.isPinned(context, it) }
                SubzeroPinnedTabs.setPinned(context, tabId, true)
                if (target != null) components.useCases.tabsUseCases.moveTabs(listOf(tabId), target, false)
            } else {
                SubzeroPinnedTabs.setPinned(context, tabId, false)
                val lastPinned = siblings.lastOrNull { SubzeroPinnedTabs.isPinned(context, it) }
                if (lastPinned != null) components.useCases.tabsUseCases.moveTabs(listOf(tabId), lastPinned, true)
            }
        })
        if (media != null) {
            MenuEntry(if (media.muted) "Unmute site" else "Mute site", onClick = act {
                media.controller.muteAudio(!media.muted)
            })
        }
        HorizontalDivider(color = colors.outlineVariant)

        val others = components.core.store.state.getNormalOrPrivateTabs(isPrivate).map { it.id }.filter { it != tabId }
        if (others.isNotEmpty()) {
            MenuEntry("Close other tabs", onClick = act {
                others.forEach { SubzeroPinnedTabs.setPinned(context, it, false) }
                components.useCases.tabsUseCases.removeTabs(others)
            })
        }
        MenuEntry("Close", bold = true, onClick = act {
            SubzeroPinnedTabs.setPinned(context, tabId, false)
            onCloseTab()
        })
    }
}

@Composable
private fun MenuEntry(label: String, bold: Boolean = false, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        },
        onClick = onClick,
    )
}
