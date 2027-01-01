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

package com.android.systemui.keyguard.domain.interactor

import android.provider.Settings
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Background
import com.android.systemui.media.remedia.ui.compose.MediaPresentationStyle
import com.android.systemui.shared.settings.data.repository.SystemSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Keeps the style of the media player, so the lock screen does not start with the wrong one. */
@SysUISingleton
class KeyguardMediaStyleInteractor
@Inject
constructor(
    @Background backgroundScope: CoroutineScope,
    settingsRepository: SystemSettingsRepository,
) {
    val style: StateFlow<MediaPresentationStyle> =
        settingsRepository
            .intSetting(Settings.System.LOCKSCREEN_MEDIA_STYLE, STYLE_DEFAULT)
            .map {
                if (it == STYLE_COVER) MediaPresentationStyle.Cover
                else MediaPresentationStyle.Default
            }
            .stateIn(backgroundScope, SharingStarted.Eagerly, MediaPresentationStyle.Default)

    private companion object {
        private const val STYLE_DEFAULT = 0
        private const val STYLE_COVER = 1
    }
}
