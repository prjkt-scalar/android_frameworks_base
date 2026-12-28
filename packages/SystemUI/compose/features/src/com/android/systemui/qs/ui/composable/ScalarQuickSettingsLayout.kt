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

import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.compose.PlatformSliderDefaults
import com.android.compose.animation.scene.ContentScope
import com.android.compose.animation.scene.content.state.TransitionState
import com.android.systemui.brightness.ui.compose.BrightnessSliderContainer
import com.android.systemui.brightness.ui.compose.ContainerColors
import com.android.systemui.compose.modifiers.sysuiResTag
import com.android.systemui.development.ui.compose.BuildNumber
import com.android.systemui.development.ui.viewmodel.BuildNumberViewModel
import com.android.systemui.lifecycle.rememberViewModel
import com.android.systemui.media.remedia.ui.compose.Media
import com.android.systemui.media.remedia.ui.compose.MediaPresentationStyle
import com.android.systemui.qs.composefragment.ui.GridAnchor
import com.android.systemui.qs.panels.ui.compose.TileGrid
import com.android.systemui.qs.panels.ui.compose.toolbar.ScalarToolbar
import com.android.systemui.qs.panels.ui.viewmodel.toolbar.ToolbarViewModel
import com.android.systemui.qs.scalar.ui.compose.ScalarStyle
import com.android.systemui.qs.ui.composable.QuickSettingsShade.systemGestureExclusionInShade
import com.android.systemui.qs.ui.viewmodel.QuickSettingsContainerViewModel
import com.android.systemui.shade.ui.composable.OverlayShade
import com.android.systemui.shade.ui.composable.QuickSettingsOverlayClock
import com.android.systemui.shade.ui.composable.QuickSettingsOverlayPrivacyChip
import com.android.systemui.volume.panel.component.volume.slider.ui.viewmodel.AudioStreamSliderViewModel
import com.android.systemui.volume.panel.component.volume.ui.composable.VolumeSlider

@Composable
fun ContentScope.ScalarQuickSettingsLayout(
    qsContainerViewModel: QuickSettingsContainerViewModel,
    toolbarViewModelFactory: ToolbarViewModel.Factory,
    buildNumberViewModelFactory: BuildNumberViewModel.Factory,
    isTransparencyEnabled: Boolean,
    volumeSliderViewModel: AudioStreamSliderViewModel?,
    modifier: Modifier = Modifier,
) {
    val headerViewModel = qsContainerViewModel.shadeHeaderViewModel
    val toolbarViewModel =
        rememberViewModel("ScalarQuickSettingsLayout") { toolbarViewModelFactory.create() }

    Column(modifier = modifier.padding(horizontal = ScalarStyle.HorizontalPadding)) {
        QuickSettingsOverlayPrivacyChip(headerViewModel)
        Row(
            horizontalArrangement = spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            QuickSettingsOverlayClock(headerViewModel, Modifier.weight(1f))
            ScalarToolbar(
                viewModel = toolbarViewModel,
                isFullyVisible = { layoutState.isIdle(contentKey) },
                modifier = Modifier.sysuiResTag("quick_settings_toolbar"),
            )
        }

        Column(
            verticalArrangement = spacedBy(ScalarStyle.Spacing),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) {
            if (qsContainerViewModel.showMedia && qsContainerViewModel.isMediaInOverlay) {
                Media(
                    viewModelFactory = qsContainerViewModel.mediaViewModelFactory,
                    presentationStyle = MediaPresentationStyle.Compact,
                    behavior = QuickSettingsContainerViewModel.mediaUiBehavior,
                    onDismissed = qsContainerViewModel::onMediaSwipeToDismiss,
                    location = Media.Location.QS,
                )
            }

            Box(Modifier.padding(bottom = 6.dp)) {
                GridAnchor()
                TileGrid(
                    viewModel = qsContainerViewModel.tileGridViewModel,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val exclusionModifier =
                Modifier.systemGestureExclusionInShade(
                    enabled = { layoutState.transitionState is TransitionState.Idle }
                )

            if (qsContainerViewModel.isBrightnessSliderVisible) {
                Box(exclusionModifier) {
                    BrightnessSliderContainer(
                        viewModel = qsContainerViewModel.brightnessSliderViewModel,
                        containerColors =
                            ContainerColors(
                                idleColor = Color.Transparent,
                                mirrorColor =
                                    OverlayShade.Colors.panelBackground(isTransparencyEnabled),
                            ),
                        dimensions =
                            QuickSettingsShade.Dimensions.brightnessSliderDimensions.copy(
                                verticalPadding = 0.dp
                            ),
                    )
                }
            }

            if (volumeSliderViewModel != null) {
                val volumeSliderState by volumeSliderViewModel.slider.collectAsStateWithLifecycle()
                Box(exclusionModifier) {
                    VolumeSlider(
                        showLabel = false,
                        state = volumeSliderState,
                        onValueChange = {
                            volumeSliderViewModel.onValueChanged(volumeSliderState, it)
                        },
                        onValueChangeFinished = { volumeSliderViewModel.onValueChangeFinished() },
                        onIconTapped = { volumeSliderViewModel.toggleMuted(volumeSliderState) },
                        sliderColors = PlatformSliderDefaults.defaultPlatformSliderColors(),
                        hapticsViewModelFactory =
                            volumeSliderViewModel.getSliderHapticsViewModelFactory(),
                        dimensions =
                            QuickSettingsShade.Dimensions.VolumeSliderDimensions.copy(
                                thumbHeight = ScalarStyle.SliderHeight,
                                verticalPadding = 0.dp,
                            ),
                    )
                }
            }

            val buildNumberViewModel =
                rememberViewModel("ScalarQuickSettingsLayout.BuildNumber") {
                    buildNumberViewModelFactory.create()
                }
            if (buildNumberViewModel.buildNumber != null) {
                BuildNumber(viewModel = buildNumberViewModel, modifier = Modifier)
            }

            Spacer(Modifier.height(ScalarStyle.Spacing))
        }
    }
}
