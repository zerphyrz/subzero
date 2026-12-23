/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val STAR_COUNT = 140
private const val TWO_PI = (2 * PI).toFloat()
private const val CYCLE_MS = 12_000
private const val HUE_SHIFT = 60f

private class Star(val x: Float, val y: Float, val radius: Float, val speed: Int, val phase: Float, val tinted: Boolean)

/**
 * The animated backdrop the user picked for the start page ([SubzeroSettings.startBackdrop]), drawn behind its
 * content. Draws nothing when the backdrop is off.
 */
@Composable
fun SubzeroStartBackdrop(modifier: Modifier = Modifier) {
    val backdrop = LocalContext.current.subzero.startBackdrop
    if (backdrop == SubzeroBackdrop.NONE) return
    SubzeroBackdropCanvas(backdrop, modifier)
}

/** Draws [backdrop], animated. Also used for the small previews in the Customize screen. */
@Composable
fun SubzeroBackdropCanvas(backdrop: SubzeroBackdrop, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val time by
        rememberInfiniteTransition(label = "subzeroBackdrop")
            .animateFloat(
                initialValue = 0f,
                targetValue = TWO_PI,
                animationSpec = infiniteRepeatable(tween(CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
                label = "subzeroBackdropTime",
            )
    val stars = remember {
        val random = Random(seed = 7)
        List(STAR_COUNT) {
            Star(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = 0.6f + random.nextFloat() * 1.8f,
                speed = 1 + random.nextInt(3),
                phase = random.nextFloat() * TWO_PI,
                tinted = random.nextInt(5) == 0,
            )
        }
    }

    Canvas(modifier.fillMaxSize()) {
        when (backdrop) {
            SubzeroBackdrop.STARS -> drawStars(stars, time, accent)
            SubzeroBackdrop.AURORA -> drawAurora(time, accent)
            SubzeroBackdrop.GLOW -> drawGlow(time, accent)
            SubzeroBackdrop.NONE -> Unit
        }
    }
}

private fun DrawScope.drawStars(stars: List<Star>, time: Float, accent: Color) {
    val density = density
    stars.forEach { star ->
        val twinkle = 0.25f + 0.75f * abs(sin(time * star.speed + star.phase))
        // A slow sideways drift; the integer speeds keep the loop seamless.
        val drift = sin(time + star.phase) * 6f * density
        drawCircle(
            color = (if (star.tinted) accent else Color.White).copy(alpha = twinkle),
            radius = star.radius * density,
            center = Offset(star.x * size.width + drift, star.y * size.height),
        )
    }
}

private fun DrawScope.drawAurora(time: Float, accent: Color) {
    val second = shiftHue(accent, HUE_SHIFT)
    val third = shiftHue(accent, -HUE_SHIFT)
    val blobs =
        listOf(
            Triple(accent, Offset(0.3f + 0.15f * cos(time), 0.25f + 0.08f * sin(time)), 0.55f),
            Triple(second, Offset(0.7f + 0.12f * sin(time), 0.35f + 0.1f * cos(time)), 0.5f),
            Triple(third, Offset(0.5f + 0.2f * sin(time + 2f), 0.15f + 0.06f * cos(time + 1f)), 0.45f),
        )
    blobs.forEach { (color, center, scale) ->
        val c = Offset(center.x * size.width, center.y * size.height)
        val radius = size.minDimension * scale + size.width * 0.15f
        drawCircle(
            brush = Brush.radialGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent), center = c, radius = radius),
            radius = radius,
            center = c,
        )
    }
}

private fun DrawScope.drawGlow(time: Float, accent: Color) {
    val pulse = 0.18f + 0.08f * sin(time * 2)
    val center = Offset(size.width / 2, 0f)
    val radius = maxOf(size.width, size.height) * 0.8f
    drawCircle(
        brush = Brush.radialGradient(listOf(accent.copy(alpha = pulse), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

private fun shiftHue(color: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}
