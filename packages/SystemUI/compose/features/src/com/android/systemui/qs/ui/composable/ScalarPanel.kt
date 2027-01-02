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

package com.android.systemui.qs.ui.composable

import android.media.AudioManager
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.compose.PlatformSliderDefaults
import com.android.compose.animation.scene.ContentScope
import com.android.compose.animation.scene.content.state.TransitionState
import com.android.compose.gesture.gesturesDisabled
import com.android.compose.modifiers.thenIf
import com.android.settingslib.volume.shared.model.AudioStream
import com.android.systemui.brightness.ui.compose.BrightnessSliderContainer
import com.android.systemui.brightness.ui.compose.ContainerColors
import com.android.systemui.qs.composefragment.HarmonyTopRow
import com.android.systemui.qs.composefragment.ui.GridAnchor
import com.android.systemui.qs.panels.ui.compose.TileGrid
import com.android.systemui.qs.panels.ui.viewmodel.TileViewModel
import com.android.systemui.qs.scalar.ui.compose.LocalScalarCapsules
import com.android.systemui.qs.scalar.ui.compose.LocalScalarStyle
import com.android.systemui.qs.scalar.ui.compose.ScalarDeviceCards
import com.android.systemui.qs.scalar.ui.compose.ScalarMediaCard
import com.android.systemui.qs.scalar.ui.compose.ScalarStyle
import com.android.systemui.qs.shared.ui.QuickSettings.Elements
import com.android.systemui.qs.ui.composable.QuickSettingsShade.systemGestureExclusionInShade
import com.android.systemui.qs.ui.viewmodel.QuickSettingsContainerViewModel
import com.android.systemui.volume.panel.component.volume.slider.ui.viewmodel.AudioStreamSliderViewModel
import com.android.systemui.volume.panel.component.volume.ui.composable.VolumeSlider

@Composable
fun ContentScope.ScalarPanel(
    viewModel: QuickSettingsContainerViewModel,
    showMedia: Boolean,
    mirrorColor: Color,
    modifier: Modifier = Modifier,
    tilesModifier: Modifier = Modifier,
    listening: () -> Boolean = { true },
    areSlidersEnabled: Boolean = true,
    enableRevealEffect: Boolean = false,
) {
    val capsules = viewModel.capsuleTiles
    val tiles = viewModel.tileGridViewModel.tileViewModels
    val gridTiles = remember(tiles, capsules) { tiles - capsules.toSet() }

    CompositionLocalProvider(LocalScalarStyle provides true) {
        Box(modifier) {
            GridAnchor()
            Column(verticalArrangement = spacedBy(ScalarStyle.Spacing)) {
                if (showMedia) {
                    HarmonyTopRow(
                        media = {
                            Element(Elements.ScalarMedia, Modifier) {
                                ScalarMediaCard(
                                    viewModelFactory = viewModel.mediaViewModelFactory,
                                    isVisible = listening,
                                )
                            }
                        },
                        cards = {
                            Capsules(
                                viewModel,
                                capsules.take(CAPSULES_PER_BLOCK),
                                listening,
                                enableRevealEffect,
                            )
                        },
                    )
                }
                Row(horizontalArrangement = spacedBy(ScalarStyle.Spacing)) {
                    Capsules(
                        viewModel,
                        if (showMedia) capsules.drop(CAPSULES_PER_BLOCK)
                        else capsules.take(CAPSULES_PER_BLOCK),
                        listening,
                        enableRevealEffect,
                        Modifier.weight(1f),
                    )
                    Element(Elements.ScalarSliders, Modifier.weight(1f)) {
                        Sliders(viewModel, mirrorColor, areSlidersEnabled)
                    }
                }
                if (!showMedia) {
                    Row(horizontalArrangement = spacedBy(ScalarStyle.Spacing)) {
                        capsules.drop(CAPSULES_PER_BLOCK).forEach {
                            Capsules(
                                viewModel,
                                remember(it) { listOf(it) },
                                listening,
                                enableRevealEffect,
                                Modifier.weight(1f),
                            )
                        }
                    }
                }
                TileGrid(
                    viewModel = viewModel.tileGridViewModel,
                    tiles = gridTiles,
                    listening = listening,
                    enableRevealEffect = enableRevealEffect,
                    modifier =
                        Modifier.padding(top = 5.dp)
                            .element(Elements.QuickSettingsTiles)
                            .then(tilesModifier),
                )
                Element(Elements.ScalarDevices, Modifier.fillMaxWidth()) {
                    ScalarDeviceCards(viewModel.scalarDevicesViewModel)
                }
            }
        }
    }
}

@Composable
private fun ContentScope.Capsules(
    viewModel: QuickSettingsContainerViewModel,
    tiles: List<TileViewModel>,
    listening: () -> Boolean,
    enableRevealEffect: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (tiles.isNotEmpty()) {
            CompositionLocalProvider(LocalScalarCapsules provides true) {
                TileGrid(
                    viewModel = viewModel.tileGridViewModel,
                    tiles = tiles,
                    listening = listening,
                    enableRevealEffect = enableRevealEffect,
                )
            }
        }
    }
}

@Composable
private fun ContentScope.Sliders(
    viewModel: QuickSettingsContainerViewModel,
    mirrorColor: Color,
    isEnabled: Boolean,
) {
    val coroutineScope = rememberCoroutineScope()
    val volumeViewModel =
        remember(viewModel, coroutineScope) {
            viewModel.volumeSliderViewModelFactory.create(
                AudioStreamSliderViewModel.FactoryAudioStreamWrapper(AudioStream(AudioManager.STREAM_MUSIC)),
                coroutineScope,
            )
        }
    val volumeState by volumeViewModel.slider.collectAsStateWithLifecycle()

    Row(
        horizontalArrangement = spacedBy(ScalarStyle.Spacing),
        modifier =
            Modifier.fillMaxWidth()
                .height(ScalarStyle.BlockHeight)
                .systemGestureExclusionInShade(
                    enabled = { layoutState.transitionState is TransitionState.Idle }
                )
                .thenIf(!isEnabled) { Modifier.gesturesDisabled() },
    ) {
        if (viewModel.isBrightnessSliderVisible) {
            Box(Modifier.weight(1f)) {
                BrightnessSliderContainer(
                    viewModel = viewModel.brightnessSliderViewModel,
                    containerColors =
                        ContainerColors(idleColor = Color.Transparent, mirrorColor = mirrorColor),
                    dimensions =
                        QuickSettingsShade.Dimensions.brightnessSliderDimensions.copy(
                            verticalPadding = 0.dp,
                            backgroundRoundedCorner = 44.dp,
                        ),
                    isVertical = true,
                )
            }
        }
        VolumeSlider(
            showLabel = false,
            state = volumeState,
            onValueChange = { volumeViewModel.onValueChanged(volumeState, it) },
            onValueChangeFinished = { volumeViewModel.onValueChangeFinished() },
            onIconTapped = { volumeViewModel.toggleMuted(volumeState) },
            sliderColors = PlatformSliderDefaults.defaultPlatformSliderColors(),
            hapticsViewModelFactory = volumeViewModel.getSliderHapticsViewModelFactory(),
            dimensions =
                QuickSettingsShade.Dimensions.VolumeSliderDimensions.copy(
                    thumbHeight = ScalarStyle.BlockHeight,
                    verticalPadding = 0.dp,
                ),
            isVertical = true,
            modifier = Modifier.weight(1f),
        )
    }
}

private const val CAPSULES_PER_BLOCK = 2
