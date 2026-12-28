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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.compose.theme.LocalAndroidColorScheme

val LocalScalarStyle = staticCompositionLocalOf { false }

object ScalarStyle {
    val HorizontalPadding = 20.dp
    val Spacing = 10.dp
    val RowSpacing = 14.dp
    val TileHeight = 58.dp
    val TileCornerRadius = 24.dp
    val TileIconSize = 24.dp
    val TileLabelSpacing = 6.dp
    val SliderHeight = 44.dp

    val accent: Color
        @Composable
        @ReadOnlyComposable
        get() = colorResource(android.R.color.system_accent1_500)

    val onAccent = Color.White
    val onAccentSecondary = Color.White.copy(alpha = 0.8f)
}

@Composable
fun ScalarSliderTrack(
    fraction: () -> Float,
    modifier: Modifier = Modifier,
    icon: @Composable (tint: Color) -> Unit,
) {
    val accent = ScalarStyle.accent
    val background = LocalAndroidColorScheme.current.surfaceEffect1
    val currentFraction by rememberUpdatedState(fraction)
    val isIconCovered by remember { derivedStateOf { currentFraction() > ICON_COVERED_FRACTION } }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            modifier
                .fillMaxWidth()
                .height(ScalarStyle.SliderHeight)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(background)
                    val width = size.width * currentFraction()
                    val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(accent, Offset(left, 0f), Size(width, size.height))
                },
    ) {
        Box(Modifier.padding(start = 14.dp).size(22.dp), contentAlignment = Alignment.Center) {
            icon(if (isIconCovered) ScalarStyle.onAccent else MaterialTheme.colorScheme.onSurface)
        }
    }
}

private const val ICON_COVERED_FRACTION = 0.1f
