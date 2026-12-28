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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.compose.animation.scene.ContentScope
import com.android.systemui.compose.modifiers.sysuiResTag
import com.android.systemui.development.ui.compose.BuildNumber
import com.android.systemui.development.ui.viewmodel.BuildNumberViewModel
import com.android.systemui.lifecycle.rememberViewModel
import com.android.systemui.qs.panels.ui.compose.toolbar.ScalarToolbar
import com.android.systemui.qs.panels.ui.viewmodel.toolbar.ToolbarViewModel
import com.android.systemui.qs.scalar.ui.compose.ScalarStyle
import com.android.systemui.qs.ui.viewmodel.QuickSettingsContainerViewModel
import com.android.systemui.scene.ui.composable.OverlayPanel
import com.android.systemui.shade.ui.composable.QuickSettingsOverlayClock
import com.android.systemui.shade.ui.composable.QuickSettingsOverlayPrivacyChip

@Composable
fun ContentScope.ScalarQuickSettingsLayout(
    qsContainerViewModel: QuickSettingsContainerViewModel,
    toolbarViewModelFactory: ToolbarViewModel.Factory,
    buildNumberViewModelFactory: BuildNumberViewModel.Factory,
    isTransparencyEnabled: Boolean,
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
            ScalarPanel(
                viewModel = qsContainerViewModel,
                showMedia = qsContainerViewModel.isMediaInOverlay,
                mirrorColor = OverlayPanel.Colors.panelBackground(isTransparencyEnabled),
            )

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
