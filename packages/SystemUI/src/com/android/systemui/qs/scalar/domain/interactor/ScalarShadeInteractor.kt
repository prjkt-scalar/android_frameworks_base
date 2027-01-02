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

package com.android.systemui.qs.scalar.domain.interactor

import android.provider.Settings
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.shared.settings.data.repository.SecureSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@SysUISingleton
class ScalarShadeInteractor
@Inject
constructor(
    @Application scope: CoroutineScope,
    private val secureSettingsRepository: SecureSettingsRepository,
) {
    val isScalarStyle: StateFlow<Boolean> =
        secureSettingsRepository
            .boolSetting(Settings.Secure.QS_SCALAR_STYLE, true)
            .stateIn(scope, SharingStarted.Eagerly, true)

    private val mediaPanel: StateFlow<Int> =
        secureSettingsRepository
            .intSetting(Settings.Secure.QS_MEDIA_PANEL, MEDIA_PANEL_BOTH)
            .stateIn(scope, SharingStarted.Eagerly, MEDIA_PANEL_BOTH)

    val isMediaInQuickSettings: StateFlow<Boolean> =
        mediaPanel
            .map { it != MEDIA_PANEL_NOTIFICATIONS }
            .stateIn(scope, SharingStarted.Eagerly, true)

    val isMediaInNotifications: StateFlow<Boolean> =
        mediaPanel
            .map { it != MEDIA_PANEL_QUICK_SETTINGS }
            .stateIn(scope, SharingStarted.Eagerly, true)

    val deviceCards: StateFlow<Int> =
        secureSettingsRepository
            .intSetting(Settings.Secure.QS_DEVICE_CARDS, DEVICE_CARDS_CONNECTED_OR_PAIR)
            .stateIn(scope, SharingStarted.Eagerly, DEVICE_CARDS_CONNECTED_OR_PAIR)

    suspend fun hidePairRow() {
        secureSettingsRepository.setInt(Settings.Secure.QS_DEVICE_CARDS, DEVICE_CARDS_CONNECTED)
    }

    companion object {
        const val DEVICE_CARDS_NONE = 0
        const val DEVICE_CARDS_CONNECTED = 1
        const val DEVICE_CARDS_CONNECTED_OR_PAIR = 2

        private const val MEDIA_PANEL_BOTH = 0
        private const val MEDIA_PANEL_QUICK_SETTINGS = 1
        private const val MEDIA_PANEL_NOTIFICATIONS = 2
    }
}
