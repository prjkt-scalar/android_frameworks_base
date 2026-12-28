/*
 * Copyright (C) 2026 The PenguinOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.qs.composefragment

import android.content.Context
import android.service.quicksettings.Tile
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.android.systemui.common.shared.model.Icon
import com.android.systemui.qs.panels.ui.compose.TileListener
import com.android.systemui.qs.panels.ui.compose.infinitegrid.SmallTileContent
import com.android.systemui.qs.panels.ui.viewmodel.IconProvider
import com.android.systemui.qs.panels.ui.viewmodel.TileUiState
import com.android.systemui.qs.panels.ui.viewmodel.TileViewModel
import com.android.systemui.qs.panels.ui.viewmodel.toIconProvider
import com.android.systemui.qs.panels.ui.viewmodel.toUiState
import com.android.systemui.qs.scalar.ui.compose.ScalarStyle
import com.android.systemui.qs.tileimpl.QSTileImpl
import com.android.systemui.res.R

private val HarmonyAccent = Color(0xFF0A59F7)

private const val BluetoothSpec = "bt"

@Composable
fun Modifier.harmonyCard(): Modifier =
    clip(RoundedCornerShape(ScalarStyle.CardCornerRadius)).background(ScalarStyle.container)

@Composable
private fun ListenTo(tiles: List<TileViewModel>) {
    var listening by remember { mutableStateOf(false) }
    LifecycleStartEffect(Unit) {
        listening = true
        onStopOrDispose { listening = false }
    }
    TileListener(tiles) { listening }
}

@Composable
fun HarmonyTopRow(
    media: @Composable () -> Unit,
    cards: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(ScalarStyle.BlockHeight),
        horizontalArrangement = spacedBy(ScalarStyle.Spacing),
    ) {
        Box(Modifier.weight(1f).fillMaxSize()) { media() }
        Box(Modifier.weight(1f).fillMaxSize()) { cards() }
    }
}

@Composable
fun HarmonyIdleMedia() {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        MaterialIcon(
            painter = painterResource(R.drawable.ic_music_note),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = stringResource(R.string.harmony_not_playing),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HarmonyConnectedDevices(tiles: List<TileViewModel>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val defaults =
        remember(context) {
            mapOf(
                BluetoothSpec to context.getString(R.string.quick_settings_bluetooth_label),
                "hotspot" to context.getString(R.string.quick_settings_hotspot_label),
            )
        }
    val candidates = remember(tiles) { tiles.filter { it.spec.spec in defaults } }
    if (candidates.isEmpty()) return
    ListenTo(candidates)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = spacedBy(ScalarStyle.Spacing)) {
        candidates.forEach { tile ->
            val (uiState, icon) = rememberTileState(tile)
            val connected =
                uiState.visualState == Tile.STATE_ACTIVE &&
                    uiState.label.isNotBlank() &&
                    uiState.label != defaults[tile.spec.spec]
            if (connected) HarmonyDeviceCard(tile, uiState.label, uiState.secondaryLabel, icon)
        }
    }
}

@Composable
private fun HarmonyDeviceCard(
    tile: TileViewModel,
    name: String,
    status: String,
    icon: Icon,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .harmonyCard()
                .clickable { tile.mainClick(null) }
                .padding(16.dp),
        horizontalArrangement = spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            SmallTileContent(iconProvider = { icon }, color = HarmonyAccent, size = { 28.dp })
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    listOf(stringResource(R.string.harmony_connected), status)
                        .filter { it.isNotBlank() }
                        .joinToString(" | "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun rememberTileState(tile: TileViewModel): Pair<TileUiState, Icon> {
    val context = LocalContext.current
    val resources = context.resources
    val state by
        produceState(
            tile.currentState.let { it.toUiState(resources) to it.toIconProvider() },
            tile,
            resources,
        ) {
            tile.state.collect { value = it.toUiState(resources) to it.toIconProvider() }
        }
    return state.first to context.folderIcon(state.second)
}

internal fun Context.folderIcon(icon: IconProvider): Icon {
    return icon.icon?.let {
        if (it is QSTileImpl.ResourceIcon) {
            Icon.Resource(it.resId, null)
        } else {
            Icon.Loaded(it.getDrawable(this), null)
        }
    } ?: Icon.Resource(R.drawable.ic_error_outline, null)
}

internal fun TileViewModel.primaryAction(uiState: TileUiState) {
    if (uiState.handlesToggleClick) toggleClick() else mainClick(null)
}
