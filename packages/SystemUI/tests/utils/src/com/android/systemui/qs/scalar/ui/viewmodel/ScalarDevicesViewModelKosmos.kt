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

package com.android.systemui.qs.scalar.ui.viewmodel

import android.content.applicationContext
import com.android.systemui.bluetooth.qsdialog.bluetoothDeviceMetadataInteractor
import com.android.systemui.bluetooth.qsdialog.bluetoothStateInteractor
import com.android.systemui.bluetooth.qsdialog.deviceItemActionInteractorImpl
import com.android.systemui.bluetooth.qsdialog.deviceItemInteractor
import com.android.systemui.classifier.domain.interactor.falsingInteractor
import com.android.systemui.kosmos.Kosmos
import com.android.systemui.kosmos.testDispatcher
import com.android.systemui.plugins.activityStarter
import com.android.systemui.qs.scalar.domain.interactor.scalarShadeInteractor
import com.android.systemui.statusbar.pipeline.audio.data.repository.wiredAudioDeviceRepository
import com.android.systemui.statusbar.policy.fakeBluetoothController

val Kosmos.scalarDevicesViewModelFactory by
    Kosmos.Fixture {
        object : ScalarDevicesViewModel.Factory {
            override fun create(): ScalarDevicesViewModel {
                return ScalarDevicesViewModel(
                    context = applicationContext,
                    backgroundDispatcher = testDispatcher,
                    scalarShadeInteractor = scalarShadeInteractor,
                    deviceItemInteractor = deviceItemInteractor,
                    deviceItemActionInteractor = deviceItemActionInteractorImpl,
                    bluetoothStateInteractor = bluetoothStateInteractor,
                    bluetoothDeviceMetadataInteractor = bluetoothDeviceMetadataInteractor,
                    bluetoothController = fakeBluetoothController,
                    wiredAudioDeviceRepository = wiredAudioDeviceRepository,
                    activityStarter = activityStarter,
                    falsingInteractor = falsingInteractor,
                )
            }
        }
    }
