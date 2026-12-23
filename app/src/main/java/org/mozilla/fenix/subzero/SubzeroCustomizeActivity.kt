/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import mozilla.components.compose.base.theme.Theme
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.subzero.SubzeroChrome.subzeroTabStripColor
import org.mozilla.fenix.subzero.SubzeroChrome.subzeroToolbarColor
import org.mozilla.fenix.theme.FirefoxTheme
import mozilla.components.ui.icons.R as iconsR

/** Theme mode options shown in the Customize screen. */
private enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

/**
 * Subzero "Customize" screen: accent color, dark background style, light/dark mode and how private
 * (incognito) tabs are themed. Every change is previewed live and applied to the browser on return.
 */
class SubzeroCustomizeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.NormalTheme)
        theme.applyStyle(subzero.accentFor(isPrivate = false).styleRes, true)
        if (isNight()) theme.applyStyle(subzero.background.styleRes, true)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var version by mutableIntStateOf(0)
            val bump: () -> Unit = {
                version++
                subzero.themeVersion++
                // Rebuild the screen so the new colors (Compose and classic views alike) show right away.
                // The scroll position is kept across the rebuild.
                recreate()
            }
            // Reading [version] here makes the whole theme recompose (and re-read the settings) on every change.
            val dark =
                version.let {
                    when (currentMode()) {
                        ThemeMode.LIGHT -> false
                        ThemeMode.DARK -> true
                        ThemeMode.SYSTEM -> isNight()
                    }
                }
            // A fresh composition per change, so the theme is rebuilt from the new settings.
            key(version) {
                FirefoxTheme(theme = if (dark) Theme.Dark else Theme.Light) {
                    CustomizeScreen(onChanged = bump, onBack = ::finish)
                }
            }
        }
    }

    private fun currentMode(): ThemeMode {
        val s = components.settings
        return when {
            s.shouldUseLightTheme -> ThemeMode.LIGHT
            s.shouldUseDarkTheme || s.shouldUseOledTheme -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    private fun isNight(): Boolean =
        (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun setMode(mode: ThemeMode) {
        val s = components.settings
        s.shouldUseLightTheme = mode == ThemeMode.LIGHT
        s.shouldUseDarkTheme = mode == ThemeMode.DARK
        s.shouldUseOledTheme = false
        s.shouldFollowDeviceTheme = mode == ThemeMode.SYSTEM
        s.preferences.edit { putBoolean(getString(R.string.pref_key_auto_battery_theme), false) }
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun CustomizeScreen(onChanged: () -> Unit, onBack: () -> Unit) {
        val prefs = subzero
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier.widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .systemBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_back_24),
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier =
                            Modifier.align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .clickable(onClick = onBack)
                                .padding(10.dp),
                    )
                    Text(
                        "Customize",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                Preview()

                SectionTitle("THEME")
                Group {
                    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = currentMode() == mode
                            Box(
                                modifier =
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        )
                                        .clickable {
                                            setMode(mode)
                                            onChanged()
                                        }
                                        .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    mode.label,
                                    color =
                                        if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                SectionTitle("ACCENT COLOR")
                Group {
                    AccentPicker(
                        selected = prefs.accent,
                        custom = prefs.customAccent,
                        onPick = {
                            prefs.accent = it
                            prefs.customAccent = null
                            onChanged()
                        },
                        onCustom = {
                            prefs.customAccent = it
                            onChanged()
                        },
                    )
                }

                SectionTitle("DARK BACKGROUND")
                Group {
                    BackgroundPicker(
                        selected = prefs.background,
                        custom = prefs.customBackground,
                        onPick = {
                            prefs.background = it
                            prefs.customBackground = null
                            onChanged()
                        },
                        onCustom = {
                            prefs.customBackground = it
                            onChanged()
                        },
                    )
                }

                SectionTitle("TABS")
                Group {
                    Text(
                        "Tab corners",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 18.dp, top = 14.dp),
                    )
                    ChipRow(
                        options = SubzeroTabStyle.entries,
                        selected = prefs.tabStyle,
                        label = { it.label },
                        preview = { TabShapePreview(it) },
                    ) {
                        prefs.tabStyle = it
                        onChanged()
                    }
                    SwitchRow(label = "Accent line on the active tab", checked = prefs.accentActiveTab) {
                        prefs.accentActiveTab = it
                        onChanged()
                    }
                }

                SectionTitle("START PAGE")
                Group {
                    Text(
                        "Animated backdrop",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 18.dp, top = 14.dp),
                    )
                    ChipRow(
                        options = SubzeroBackdrop.entries,
                        selected = prefs.startBackdrop,
                        label = { it.label },
                        preview = { BackdropPreview(it) },
                    ) {
                        prefs.startBackdrop = it
                        onChanged()
                    }
                }

                SectionTitle("PRIVATE TABS")
                Group {
                    SwitchRow(
                        label = "Use the same theme as normal tabs",
                        checked = prefs.privateUsesNormalTheme,
                    ) {
                        prefs.privateUsesNormalTheme = it
                        onChanged()
                    }
                    if (!prefs.privateUsesNormalTheme) {
                        Text(
                            "Private accent",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 18.dp, top = 8.dp),
                        )
                        AccentPicker(
                            selected = prefs.privateAccent,
                            custom = prefs.privateCustomAccent,
                            onPick = {
                                prefs.privateAccent = it
                                prefs.privateCustomAccent = null
                                onChanged()
                            },
                            onCustom = {
                                prefs.privateCustomAccent = it
                                onChanged()
                            },
                        )
                        Text(
                            "Private background",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 18.dp, top = 4.dp),
                        )
                        BackgroundPicker(
                            selected = prefs.privateBackground,
                            custom = prefs.privateCustomBackground,
                            onPick = {
                                prefs.privateBackground = it
                                prefs.privateCustomBackground = null
                                onChanged()
                            },
                            onCustom = {
                                prefs.privateCustomBackground = it
                                onChanged()
                            },
                        )
                    }
                }

                SectionTitle("AD BLOCKER")
                Group {
                    SwitchRow(label = "Block ads and trackers", checked = SubzeroAdBlocker.isEnabled(this@SubzeroCustomizeActivity)) {
                        SubzeroAdBlocker.setEnabled(this@SubzeroCustomizeActivity, it)
                        onChanged()
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    private fun Preview() {
        val colors = MaterialTheme.colorScheme
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surfaceContainerHighest)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("Search or type URL", color = colors.onSurfaceVariant, fontSize = 13.sp)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).border(2.dp, colors.onSurface, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("1", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surfaceContainerHigh).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_sz_heart_24),
                    contentDescription = null,
                    tint = colors.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text("Favorites", color = colors.onSurface, modifier = Modifier.weight(1f))
                SubzeroSwitch(checked = true, onCheckedChange = {})
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.primary)
                    .padding(horizontal = 28.dp, vertical = 10.dp)
            ) {
                Text("+", color = colors.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun AccentPicker(
        selected: SubzeroAccent,
        custom: Long?,
        onPick: (SubzeroAccent) -> Unit,
        onCustom: (Long) -> Unit,
    ) {
        var showPicker by remember { mutableStateOf(false) }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SubzeroAccent.entries.forEach { accent ->
                AccentSwatch(isSelected = custom == null && accent == selected, onClick = { onPick(accent) }) {
                    Box(Modifier.fillMaxSize().background(Color(accent.color)))
                }
            }
            // Custom color: a rainbow swatch that opens the color picker.
            AccentSwatch(isSelected = custom != null, onClick = { showPicker = true }) {
                Box(
                    Modifier.fillMaxSize().background(Brush.sweepGradient(subzeroHueColors())),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(24.dp)
                            .clip(CircleShape)
                            .background(if (custom != null) Color(custom) else MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (custom == null) {
                            Text("+", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Text(
            if (custom != null) "Custom  ${subzeroHex(custom)}" else selected.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 16.dp, bottom = 10.dp),
        )
        if (showPicker) {
            SubzeroColorPickerDialog(
                initial = custom ?: selected.color,
                onDismiss = { showPicker = false },
                onPick = {
                    showPicker = false
                    onCustom(it)
                },
            )
        }
    }

    @Composable
    private fun AccentSwatch(isSelected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
        Box(
            modifier =
                Modifier.size(44.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 3.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                        shape = CircleShape,
                    )
                    .padding(if (isSelected) 5.dp else 0.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
        ) {
            content()
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun BackgroundPicker(
        selected: SubzeroBackground,
        custom: Long?,
        onPick: (SubzeroBackground) -> Unit,
        onCustom: (Long) -> Unit,
    ) {
        var showPicker by remember { mutableStateOf(false) }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SubzeroBackground.entries.forEach { bg ->
                BackgroundTile(
                    label = bg.label,
                    isSelected = custom == null && bg == selected,
                    background = Color(bg.background),
                    bar = Color(bg.high),
                    onClick = { onPick(bg) },
                )
            }
            val resolved = custom?.let { SubzeroBackgroundColors.of(selected, it) }
            BackgroundTile(
                label = if (custom != null) "Custom" else "Custom…",
                isSelected = custom != null,
                background = resolved?.let { Color(it.background) },
                bar = resolved?.let { Color(it.high) },
                onClick = { showPicker = true },
            )
        }
        if (custom != null) {
            Text(
                "Custom  ${subzeroHex(SubzeroBackgroundColors.of(selected, custom).background)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 10.dp),
            )
        }
        if (showPicker) {
            SubzeroColorPickerDialog(
                initial = custom ?: selected.background,
                title = "Custom background",
                onDismiss = { showPicker = false },
                onPick = {
                    showPicker = false
                    onCustom(it)
                },
            )
        }
    }

    /** One background swatch; with a null [background] it is the rainbow "custom" tile. */
    @Composable
    private fun BackgroundTile(label: String, isSelected: Boolean, background: Color?, bar: Color?, onClick: () -> Unit) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(width = 64.dp, height = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            shape = RoundedCornerShape(14.dp),
                        )
                        .background(
                            if (background != null) {
                                Brush.linearGradient(listOf(background, background))
                            } else {
                                Brush.sweepGradient(subzeroHueColors())
                            }
                        )
                        .padding(8.dp),
                contentAlignment = if (background != null) Alignment.BottomCenter else Alignment.Center,
            ) {
                if (background != null && bar != null) {
                    Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)).background(bar))
                } else {
                    Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
        }
    }

    /** A row of selectable option cards with a small live preview each. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun <T> ChipRow(
        options: List<T>,
        selected: T,
        label: (T) -> String,
        preview: @Composable (T) -> Unit,
        onPick: (T) -> Unit,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onPick(option) }.padding(4.dp),
                ) {
                    Box(
                        modifier =
                            Modifier.size(width = 84.dp, height = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                        contentAlignment = Alignment.Center,
                    ) {
                        preview(option)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label(option), color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                }
            }
        }
    }

    @Composable
    private fun TabShapePreview(style: SubzeroTabStyle) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(14.dp).background(MaterialTheme.colorScheme.subzeroTabStripColor))
            Box(
                Modifier.fillMaxWidth()
                    .height(18.dp)
                    .background(MaterialTheme.colorScheme.subzeroTabStripColor)
                    .padding(start = 12.dp, end = 30.dp)
                    .clip(RoundedCornerShape(topStart = style.cornerDp.dp, topEnd = style.cornerDp.dp))
                    .background(MaterialTheme.colorScheme.subzeroToolbarColor)
            )
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.subzeroToolbarColor))
        }
    }

    @Composable
    private fun BackdropPreview(backdrop: SubzeroBackdrop) {
        if (backdrop == SubzeroBackdrop.NONE) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            SubzeroBackdropCanvas(backdrop = backdrop, modifier = Modifier.fillMaxSize())
        }
    }

    @Composable
    private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier =
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onChange(!checked) }.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, modifier = Modifier.weight(1f))
            SubzeroSwitch(checked = checked, onCheckedChange = onChange)
        }
    }

    @Composable
    private fun SectionTitle(text: String) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 8.dp),
        )
    }

    @Composable
    private fun Group(content: @Composable () -> Unit) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            content()
        }
    }
}
