/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.mozilla.fenix.R
import kotlin.math.abs
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val SWIPE_UP_THRESHOLD_DP = 36
private const val SWIPE_DIRECTION_RATIO = 1.5f
private const val EXIT_BUTTON_IDLE_ALPHA = 0.7f

/**
 * Calls [onSwipeUp] when the user drags upwards over this element (Quetta: drag the toolbar up to go fullscreen).
 *
 * The gesture is only observed, never consumed, so taps and horizontal swipes on the toolbar keep working.
 */
fun Modifier.subzeroSwipeUp(
    enabled: Boolean,
    onSwipeUp: () -> Unit,
): Modifier {
    if (!enabled) return this
    return pointerInput(onSwipeUp) {
        val threshold = SWIPE_UP_THRESHOLD_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var total = Offset.Zero
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                total += change.positionChange()
                if (!change.pressed) break
            }
            if (total.y < -threshold && abs(total.y) > abs(total.x) * SWIPE_DIRECTION_RATIO) {
                onSwipeUp()
            }
        }
    }
}

/**
 * The small "exit fullscreen" button shown while browsing in Subzero's fullscreen mode. It starts in the bottom end
 * corner and can be dragged anywhere on screen; a tap exits fullscreen.
 */
@Composable
fun SubzeroFullscreenExitButton(onExit: () -> Unit) {
    var offset by remember { mutableStateOf(Offset.Zero) }
    var parentSize by remember { mutableStateOf(IntSize.Zero) }
    var buttonBounds by remember { mutableStateOf(Rect.Zero) }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .onSizeChanged { parentSize = it },
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier =
                Modifier
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
                    .onGloballyPositioned { buttonBounds = it.boundsInParent() }
                    .size(44.dp)
                    .alpha(EXIT_BUTTON_IDLE_ALPHA)
                    .shadow(4.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            // Keep the whole button on screen.
                            val minX = offset.x - buttonBounds.left
                            val maxX = offset.x + (parentSize.width - buttonBounds.right)
                            val minY = offset.y - buttonBounds.top
                            val maxY = offset.y + (parentSize.height - buttonBounds.bottom)
                            offset =
                                Offset(
                                    (offset.x + drag.x).coerceIn(minX, maxOf(minX, maxX)),
                                    (offset.y + drag.y).coerceIn(minY, maxOf(minY, maxY)),
                                )
                        }
                    }
                    .clickable(onClick = onExit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sz_fullscreen_exit_24),
                contentDescription = stringResource(R.string.subzero_exit_fullscreen_hint),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
