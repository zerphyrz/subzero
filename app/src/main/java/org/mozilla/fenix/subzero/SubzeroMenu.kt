/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mozilla.fenix.R
import mozilla.components.ui.icons.R as iconsR

/** One extension as shown in the Subzero extensions sheet. */
data class SubzeroExtensionItem(
    val id: String,
    val name: String,
    val icon: Bitmap?,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/** Everything the Subzero menu shows and can do. Built by the hosting fragment. */
class SubzeroMenuModel(
    val isBrowsing: Boolean,
    val canGoForward: Boolean,
    val isDesktopSite: Boolean,
    val adBlockEnabled: Boolean,
    val extensions: List<SubzeroExtensionItem>,
    val onFavorites: () -> Unit,
    val onHistory: () -> Unit,
    val onDownloads: () -> Unit,
    val onPrivateTab: () -> Unit,
    val onAdBlockChanged: (Boolean) -> Unit,
    val onDesktopSiteChanged: (Boolean) -> Unit,
    val onFindInPage: () -> Unit,
    val onCustomize: () -> Unit,
    val onSettings: () -> Unit,
    val onForward: () -> Unit,
    val onAddFavorite: () -> Unit,
    val onQuit: () -> Unit,
    val onReload: () -> Unit,
    val onManageExtensions: () -> Unit,
)

private val CardShape = RoundedCornerShape(24.dp)
private val TileShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(28.dp)

/** Quetta-style main menu: a tile row, a list card and a pill shaped action bar; or the extensions page. */
@Composable
fun SubzeroMenu(model: SubzeroMenuModel, startOnExtensions: Boolean = false) {
    var showExtensions by rememberSaveable { mutableStateOf(startOnExtensions) }

    Column(
        modifier =
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
    ) {
        if (showExtensions) {
            ExtensionsPage(model = model, onBack = { showExtensions = false })
        } else {
            MainPage(model = model, onExtensions = { showExtensions = true })
        }
    }
}

@Composable
private fun MainPage(model: SubzeroMenuModel, onExtensions: () -> Unit) {
    var adBlock by remember { mutableStateOf(model.adBlockEnabled) }
    var desktop by remember { mutableStateOf(model.isDesktopSite) }

    Card {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Tile(R.drawable.ic_sz_heart_24, "Favorites", model.onFavorites)
            Tile(iconsR.drawable.mozac_ic_history_24, "History", model.onHistory)
            Tile(iconsR.drawable.mozac_ic_download_24, "Downloads", model.onDownloads)
            Tile(iconsR.drawable.mozac_ic_private_mode_24, "Private", model.onPrivateTab)
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Spacer(Modifier.height(4.dp))
        ListRow(
            icon = iconsR.drawable.mozac_ic_shield_checkmark_24,
            label = "Ad Blocker",
            onClick = {
                adBlock = !adBlock
                model.onAdBlockChanged(adBlock)
            },
            trailing = {
                SubzeroSwitch(
                    checked = adBlock,
                    onCheckedChange = {
                        adBlock = it
                        model.onAdBlockChanged(it)
                    },
                )
            },
        )
        if (model.isBrowsing) {
            ListRow(
                icon = iconsR.drawable.mozac_ic_device_desktop_24,
                label = "Desktop Site",
                onClick = {
                    desktop = !desktop
                    model.onDesktopSiteChanged(desktop)
                },
                trailing = {
                    SubzeroSwitch(
                        checked = desktop,
                        onCheckedChange = {
                            desktop = it
                            model.onDesktopSiteChanged(it)
                        },
                    )
                },
            )
            ListRow(iconsR.drawable.mozac_ic_search_24, "Find in Page", model.onFindInPage)
        }
        ListRow(R.drawable.ic_sz_palette_24, "Customize", model.onCustomize)
        ListRow(iconsR.drawable.mozac_ic_settings_24, "Settings", model.onSettings)
        Spacer(Modifier.height(6.dp))
    }

    Spacer(Modifier.height(14.dp))

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarButton(iconsR.drawable.mozac_ic_forward_24, "Forward", model.isBrowsing && model.canGoForward, model.onForward)
        BarButton(R.drawable.ic_sz_heart_plus_24, "Add to favorites", model.isBrowsing, model.onAddFavorite)
        BarButton(R.drawable.ic_sz_power_24, "Quit", true, model.onQuit)
        BarButton(iconsR.drawable.mozac_ic_extension_24, "Extensions", true, onExtensions)
        BarButton(iconsR.drawable.mozac_ic_arrow_clockwise_24, "Reload", model.isBrowsing, model.onReload)
    }
}

@Composable
private fun ExtensionsPage(model: SubzeroMenuModel, onBack: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Icon(
            painter = painterResource(iconsR.drawable.mozac_ic_back_24),
            contentDescription = "Back",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier.align(Alignment.CenterStart).clip(RoundedCornerShape(12.dp)).clickable(onClick = onBack).padding(8.dp),
        )
        Text(
            text = "Subzero Extensions",
            color = accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
        Icon(
            painter = painterResource(iconsR.drawable.mozac_ic_more_grid_24),
            contentDescription = "Manage extensions",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier.align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = model.onManageExtensions)
                    .padding(8.dp),
        )
    }

    Card {
        Spacer(Modifier.height(6.dp))
        if (model.extensions.isEmpty()) {
            Text(
                text = "No extensions installed yet",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                textAlign = TextAlign.Center,
            )
        }
        model.extensions.forEach { ext ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable(onClick = ext.onClick)
                        .padding(horizontal = 18.dp)
                        .alpha(if (ext.enabled) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (ext.icon != null) {
                    Image(
                        bitmap = ext.icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_extension_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(18.dp))
                Text(
                    text = ext.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }

    Spacer(Modifier.height(14.dp))

    Box(
        modifier =
            Modifier.fillMaxWidth()
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = model.onManageExtensions)
                .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(text = "Manage Extensions", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconsR.drawable.mozac_ic_extension_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("Powered by Subzero", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier.fillMaxWidth().clip(CardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        content()
    }
}

@Composable
private fun Tile(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Column(
        modifier =
            Modifier.width(76.dp)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ListRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(onClick = onClick).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(18.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
private fun BarButton(@DrawableRes icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier =
            Modifier.size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** A switch tinted with the user's accent color. */
@Composable
fun SubzeroSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors =
            SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
            ),
    )
}
