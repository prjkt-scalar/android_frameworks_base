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

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.compose.ui.graphics.painter.rememberDrawablePainter
import com.android.systemui.qs.scalar.ui.compose.ScalarStyle
import com.android.systemui.qs.scalar.ui.viewmodel.ScalarDeviceCard
import com.android.systemui.res.R

@Composable
fun Modifier.harmonyCard(): Modifier =
    clip(RoundedCornerShape(ScalarStyle.CardCornerRadius)).background(ScalarStyle.container)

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
fun HarmonyConnectedDevices(
    cards: List<ScalarDeviceCard>,
    onClick: (ScalarDeviceCard) -> Unit,
    onLongClick: (ScalarDeviceCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = spacedBy(ScalarStyle.Spacing),
    ) {
        cards.chunked(CARDS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = spacedBy(ScalarStyle.Spacing)) {
                row.forEach { card ->
                    HarmonyDeviceCard(
                        card = card,
                        onClick = { onClick(card) },
                        onLongClick = { onLongClick(card) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(CARDS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HarmonyDeviceCard(
    card: ScalarDeviceCard,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onSurface
    Column(
        modifier =
            modifier
                .harmonyCard()
                .combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = stringResource(R.string.accessibility_long_click_tile),
                    onLongClick = onLongClick,
                    onClick = onClick,
                )
                .heightIn(min = 82.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            MaterialIcon(
                painter = rememberDrawablePainter(card.icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.weight(1f))
            if (card.battery != null) {
                Text(
                    text = card.battery,
                    style = MaterialTheme.typography.titleMedium,
                    color = color,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = card.name,
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.harmony_connected),
            style = MaterialTheme.typography.labelSmall,
            color = color.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val CARDS_PER_ROW = 2
