/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private const val HUE_MAX = 360f
private const val HEX_DIGITS = 6
private const val RGB_MASK = 0xFFFFFFL
private const val OPAQUE = 0xFF000000L
private val thumbSize = 22.dp

/** The rainbow used for hue gradients. */
fun subzeroHueColors(): List<Color> =
    listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it % HUE_MAX, 1f, 1f) }

/** Formats an ARGB color as `#RRGGBB`. */
fun subzeroHex(argb: Long): String = "#%06X".format(argb and RGB_MASK)

private fun parseHex(text: String): Long? {
    val clean = text.trim().removePrefix("#")
    if (clean.length != HEX_DIGITS) return null
    return clean.toLongOrNull(radix = 16)?.let { it or OPAQUE }
}

private fun toHsv(argb: Long): FloatArray =
    FloatArray(3).also { android.graphics.Color.colorToHSV(argb.toInt(), it) }

/**
 * A Quetta-style custom color picker: a saturation/brightness square, a hue slider and a hex field.
 */
@Composable
fun SubzeroColorPickerDialog(
    initial: Long,
    title: String = "Custom color",
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    val start = remember { toHsv(initial) }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    val current = Color.hsv(hue, sat, value)
    val currentArgb = current.toArgb().toLong() and 0xFFFFFFFFL
    var hexText by remember { mutableStateOf(subzeroHex(initial)) }

    fun syncHex() {
        hexText = subzeroHex(Color.hsv(hue, sat, value).toArgb().toLong())
    }

    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier.widthIn(max = 400.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(20.dp)
        ) {
            Text(title, color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))

            // Saturation (x) / brightness (y) square.
            BoxWithConstraints(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            ) {
                val w = constraints.maxWidth.toFloat()
                val h = constraints.maxHeight.toFloat()
                val update: (Float, Float) -> Unit = { x, y ->
                    sat = (x / w).coerceIn(0f, 1f)
                    value = 1f - (y / h).coerceIn(0f, 1f)
                    syncHex()
                }
                Box(
                    Modifier.matchParentSize()
                        .pointerInput(w, h) { detectTapGestures { update(it.x, it.y) } }
                        .pointerInput(w, h) { detectDragGestures { change, _ -> update(change.position.x, change.position.y) } }
                )
                Thumb(x = sat * w, y = (1f - value) * h, color = current)
            }

            Spacer(Modifier.height(16.dp))

            // Hue slider.
            BoxWithConstraints(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(thumbSize)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(subzeroHueColors()))
            ) {
                val w = constraints.maxWidth.toFloat()
                val update: (Float) -> Unit = { x ->
                    hue = ((x / w).coerceIn(0f, 1f) * HUE_MAX).coerceAtMost(HUE_MAX - 0.01f)
                    syncHex()
                }
                Box(
                    Modifier.matchParentSize()
                        .pointerInput(w) { detectTapGestures { update(it.x) } }
                        .pointerInput(w) { detectDragGestures { change, _ -> update(change.position.x) } }
                )
                Thumb(x = hue / HUE_MAX * w, y = with(LocalDensity.current) { thumbSize.toPx() } / 2, color = Color.hsv(hue, 1f, 1f))
            }

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(current))
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = hexText,
                    onValueChange = { text ->
                        hexText = text.take(HEX_DIGITS + 1)
                        parseHex(hexText)?.let {
                            val hsv = toHsv(it)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier =
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerHighest)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                DialogButton("Cancel", filled = false, onClick = onDismiss)
                DialogButton("Apply", filled = true, onClick = { onPick(currentArgb) })
            }
        }
    }
}

@Composable
private fun Thumb(x: Float, y: Float, color: Color) {
    val density = LocalDensity.current
    val half = thumbSize / 2
    Box(
        Modifier.offset(x = with(density) { x.toDp() } - half, y = with(density) { y.toDp() } - half)
            .size(thumbSize)
            .clip(CircleShape)
            .border(3.dp, Color.White, CircleShape)
            .background(color)
    )
}

@Composable
private fun DialogButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(if (filled) colors.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (filled) colors.onPrimary else colors.primary, fontWeight = FontWeight.Medium)
    }
}
