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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.android.compose.modifiers.thenIf
import com.android.compose.windowsizeclass.LocalWindowSizeClass

val LocalScalarStyle = staticCompositionLocalOf { false }

val LocalScalarCapsules = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun isScalarHeaderShown(): Boolean =
    LocalScalarStyle.current &&
        !LocalWindowSizeClass.current.isWidthAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
        )

@Composable
@ReadOnlyComposable
fun scalarCardDensity(): Density {
    val density = LocalDensity.current
    return if (density.fontScale > MAX_CARD_FONT_SCALE) {
        Density(density.density, MAX_CARD_FONT_SCALE)
    } else {
        density
    }
}

private const val MAX_CARD_FONT_SCALE = 1.15f

object ScalarStyle {
    val HorizontalPadding = 22.dp
    val Spacing = 11.dp
    val RowSpacing = 14.dp
    val TileSize = 54.dp
    val CapsuleHeight = 56.dp
    val CapsulePadding = 8.dp
    val CapsuleIconSize = 40.dp
    val TileCornerRadius = 28.dp
    val TileIconSize = 24.dp
    val TileLabelSpacing = 6.dp
    val BlockHeight = CapsuleHeight * 2 + Spacing
    val CardCornerRadius = 26.dp
    val SliderHeight = 44.dp
    const val GridRows = 3
    val HeaderButtonSize = 32.dp
    val HeaderIconSize = 18.dp

    val accent: Color
        @Composable
        @ReadOnlyComposable
        get() = colorResource(android.R.color.system_accent1_500)

    val container: Color
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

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
    val background = ScalarStyle.container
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

@Composable
fun ScalarVerticalSliderTrack(
    fraction: () -> Float,
    modifier: Modifier = Modifier,
    onIconClick: (() -> Unit)? = null,
    icon: @Composable (tint: Color) -> Unit,
) {
    val accent = ScalarStyle.accent
    val background = ScalarStyle.container
    val currentFraction by rememberUpdatedState(fraction)
    val isIconCovered by remember {
        derivedStateOf { currentFraction() > VERTICAL_ICON_COVERED_FRACTION }
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier =
            modifier.fillMaxSize().clip(CircleShape).drawBehind {
                drawRect(background)
                val height = size.height * currentFraction()
                drawRect(accent, Offset(0f, size.height - height), Size(size.width, height))
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.padding(bottom = 7.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .thenIf(onIconClick != null) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { onIconClick?.invoke() },
                        )
                    }
                    .padding(7.dp),
        ) {
            icon(if (isIconCovered) ScalarStyle.onAccent else MaterialTheme.colorScheme.onSurface)
        }
    }
}

private const val VERTICAL_ICON_COVERED_FRACTION = 0.2f
