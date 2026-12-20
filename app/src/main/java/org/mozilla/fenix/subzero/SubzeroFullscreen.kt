/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay
import org.mozilla.fenix.R
import kotlin.math.abs

private const val SWIPE_UP_THRESHOLD_DP = 36
private const val SWIPE_DIRECTION_RATIO = 1.5f
private const val HINT_DURATION_MS = 3_000L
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
 * The small "exit fullscreen" button shown in the bottom end corner while browsing in Subzero's fullscreen mode,
 * with a "Tap to exit the fullscreen mode" hint for the first few seconds.
 */
@Composable
fun SubzeroFullscreenExitButton(onExit: () -> Unit) {
    var showHint by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(HINT_DURATION_MS)
        showHint = false
    }

    Row(
        modifier = Modifier.navigationBarsPadding().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(visible = showHint, enter = fadeIn(), exit = fadeOut()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.subzero_exit_fullscreen_hint),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier.clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onExit)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        Box(
            modifier =
                Modifier.size(44.dp)
                    .alpha(if (showHint) 1f else EXIT_BUTTON_IDLE_ALPHA)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
