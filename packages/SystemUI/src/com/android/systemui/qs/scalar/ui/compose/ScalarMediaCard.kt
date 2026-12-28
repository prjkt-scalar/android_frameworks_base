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

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.android.compose.animation.Expandable
import com.android.systemui.common.shared.model.ContentDescription
import com.android.systemui.common.shared.model.Icon as IconModel
import com.android.systemui.common.shared.model.asImageBitmap
import com.android.systemui.common.ui.compose.Icon
import com.android.systemui.lifecycle.rememberViewModel
import com.android.systemui.media.remedia.shared.model.MediaSessionState
import com.android.systemui.media.remedia.ui.compose.Media
import com.android.systemui.media.remedia.ui.viewmodel.MediaCardViewModel
import com.android.systemui.media.remedia.ui.viewmodel.MediaCarouselVisibility
import com.android.systemui.media.remedia.ui.viewmodel.MediaSecondaryActionViewModel
import com.android.systemui.media.remedia.ui.viewmodel.MediaViewModel
import com.android.systemui.qs.composefragment.HarmonyIdleMedia
import com.android.systemui.qs.composefragment.harmonyCard
import com.android.systemui.res.R
import kotlinx.coroutines.flow.drop

@Composable
fun ScalarMediaCard(
    viewModelFactory: MediaViewModel.Factory,
    isVisible: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel =
        rememberViewModel("ScalarMediaCard", key = context) {
            viewModelFactory.create(
                context = context,
                carouselVisibility = MediaCarouselVisibility.WhenNotEmpty,
            )
        }
    val currentIsVisible by rememberUpdatedState(isVisible)
    LaunchedEffect(viewModel) {
        viewModel.setVisibility { currentIsVisible() }
        viewModel.mediaUiEventLogger.logCarouselLocation(Media.Location.QS)
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(ScalarStyle.BlockHeight)
            .harmonyCard()
    ) {
        val cards = viewModel.cards
        if (!viewModel.isCarouselVisible || cards.isEmpty()) {
            HarmonyIdleMedia()
            return@Box
        }

        val pagerState =
            rememberPagerState(viewModel.currentIndex.coerceIn(0, cards.lastIndex)) {
                viewModel.cards.size
            }
        LaunchedEffect(viewModel.currentIndex) {
            if (pagerState.currentPage != viewModel.currentIndex) {
                pagerState.animateScrollToPage(viewModel.currentIndex)
            }
        }
        LaunchedEffect(pagerState, viewModel) {
            snapshotFlow { pagerState.settledPage }
                .drop(1)
                .collect { page ->
                    if (page < viewModel.cards.size) {
                        viewModel.onCardSelected(page)
                    }
                }
        }
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = cards.size > 1,
            key = { viewModel.cards.getOrNull(it)?.key ?: it },
        ) { page ->
            viewModel.cards.getOrNull(page)?.let {
                CompositionLocalProvider(LocalDensity provides scalarCardDensity()) {
                    CardContent(it)
                }
            }
        }
    }
}

@Composable
private fun CardContent(viewModel: MediaCardViewModel) {
    val textColor = MaterialTheme.colorScheme.onSurface
    Expandable(
        color = Color.Transparent,
        shape = RoundedCornerShape(ScalarStyle.CardCornerRadius),
        onClick = viewModel.onClick,
        useModifierBasedImplementation = true,
        modifier =
            Modifier.fillMaxSize().semantics { contentDescription = viewModel.contentDescription },
    ) {
        Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 5.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Cover(viewModel)
                Spacer(Modifier.weight(1f))
                OutputButton(viewModel.outputSwitcherChipButton)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = viewModel.title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = 1),
            )
            if (!viewModel.subtitle.isNullOrBlank()) {
                Text(
                    text = viewModel.subtitle.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Controls(viewModel, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Cover(viewModel: MediaCardViewModel) {
    val shape = RoundedCornerShape(10.dp)
    Crossfade(viewModel.background, Modifier.size(36.dp).clip(shape), label = "ScalarCover") {
        background ->
        val bitmap =
            remember(background) { (background as? IconModel.Loaded)?.asImageBitmap() }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier.fillMaxSize().background(ScalarStyle.container),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_music_note),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun OutputButton(action: MediaSecondaryActionViewModel.Action) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.size(28.dp)
                .clip(CircleShape)
                .background(ScalarStyle.container)
                .clickable(enabled = action.onClick != null, role = Role.Button) {
                    action.onClick?.invoke()
                },
    ) {
        Icon(
            icon = action.icon,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun Controls(viewModel: MediaCardViewModel, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        ControlButton(viewModel.navigation.left, 22.dp)
        val playPause = viewModel.playPauseAction
        if (playPause == null) {
            Spacer(Modifier.width(ControlWidth))
        } else if (playPause.state is MediaSessionState.Buffering) {
            Box(Modifier.width(ControlWidth), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onSurface,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            ControlButton(playPause.icon, 27.dp, playPause.onClick)
        }
        ControlButton(viewModel.navigation.right, 22.dp)
    }
}

@Composable
private fun ControlButton(action: MediaSecondaryActionViewModel, iconSize: Dp) {
    if (action is MediaSecondaryActionViewModel.Action) {
        ControlButton(action.icon, iconSize, action.onClick)
    } else {
        Spacer(Modifier.width(ControlWidth))
    }
}

@Composable
private fun ControlButton(icon: IconModel?, iconSize: Dp, onClick: (() -> Unit)?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.width(ControlWidth)
                .height(32.dp)
                .clip(CircleShape)
                .clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }
                .alpha(if (onClick == null) 0.38f else 1f),
    ) {
        if (icon != null) {
            Icon(
                icon = icon.toScalarIcon(),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun IconModel.toScalarIcon(): IconModel {
    val resId =
        when ((contentDescription as? ContentDescription.Loaded)?.description) {
            stringResource(R.string.controls_media_button_play) -> R.drawable.ic_scalar_play
            stringResource(R.string.controls_media_button_pause) -> R.drawable.ic_scalar_pause
            stringResource(R.string.controls_media_button_prev) -> R.drawable.ic_scalar_previous
            stringResource(R.string.controls_media_button_next) -> R.drawable.ic_scalar_next
            else -> return this
        }
    return IconModel.Resource(resId, contentDescription)
}

private val ControlWidth = 38.dp
