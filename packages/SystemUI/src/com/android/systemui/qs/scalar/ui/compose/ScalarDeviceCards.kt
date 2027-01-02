/*
 * Copyright (C) 2026 Project Scalar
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

package com.android.systemui.qs.scalar.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.systemui.qs.composefragment.HarmonyConnectedDevices
import com.android.systemui.qs.scalar.ui.viewmodel.ScalarDevicesViewModel
import com.android.systemui.res.R

@Composable
fun ScalarDeviceCards(viewModel: ScalarDevicesViewModel, modifier: Modifier = Modifier) {
    if (viewModel.isPairRowVisible) {
        PairRow(
            onClick = viewModel::onPairClicked,
            onDismiss = viewModel::onPairDismissed,
            modifier = modifier,
        )
        return
    }
    val cards = viewModel.cards
    if (cards.isEmpty()) {
        return
    }
    HarmonyConnectedDevices(
        cards = cards,
        onClick = viewModel::onCardClicked,
        onLongClick = viewModel::onCardLongClicked,
        modifier = modifier,
    )
}

@Composable
fun PairRow(onClick: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    Row(
        horizontalArrangement = spacedBy(ScalarStyle.CapsulePadding),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(ScalarStyle.container)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = ScalarStyle.CapsuleHeight)
                .padding(horizontal = ScalarStyle.CapsulePadding, vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.size(ScalarStyle.CapsuleIconSize)
                    .clip(CircleShape)
                    .background(ScalarStyle.container),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(ScalarStyle.TileIconSize),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.scalar_no_device_connected),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.pair_new_bluetooth_devices),
                style = MaterialTheme.typography.labelMedium,
                color = color.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.size(ScalarStyle.CapsuleIconSize)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.accessibility_desc_close),
                tint = color.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
