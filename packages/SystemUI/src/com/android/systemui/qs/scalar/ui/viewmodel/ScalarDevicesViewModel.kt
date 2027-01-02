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

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.media.AudioDeviceInfo
import android.provider.Settings
import androidx.compose.runtime.getValue
import com.android.settingslib.Utils
import com.android.settingslib.bluetooth.BluetoothUtils
import com.android.settingslib.bluetooth.CachedBluetoothDevice
import com.android.settingslib.flags.Flags.refactorBatteryLevelDisplay
import com.android.systemui.bluetooth.qsdialog.BluetoothDeviceMetadataInteractor
import com.android.systemui.bluetooth.qsdialog.BluetoothStateInteractor
import com.android.systemui.bluetooth.qsdialog.DeviceFetchTrigger
import com.android.systemui.bluetooth.qsdialog.DeviceItem
import com.android.systemui.bluetooth.qsdialog.DeviceItemActionInteractor
import com.android.systemui.bluetooth.qsdialog.DeviceItemInteractor
import com.android.systemui.bluetooth.qsdialog.DeviceItemType
import com.android.systemui.classifier.domain.interactor.FalsingInteractor
import com.android.systemui.classifier.domain.interactor.runIfNotFalseTap
import com.android.systemui.dagger.qualifiers.Background
import com.android.systemui.lifecycle.HydratedActivatable
import com.android.systemui.plugins.ActivityStarter
import com.android.systemui.qs.scalar.domain.interactor.ScalarShadeInteractor
import com.android.systemui.res.R
import com.android.systemui.shade.ShadeDisplayAware
import com.android.systemui.statusbar.pipeline.audio.data.repository.WiredAudioDeviceRepository
import com.android.systemui.statusbar.policy.BluetoothController
import com.android.systemui.utils.coroutines.flow.conflatedCallbackFlow
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onSubscription

data class ScalarDeviceCard(
    val key: String,
    val name: String,
    val icon: Drawable?,
    val battery: String?,
    val item: DeviceItem?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScalarDevicesViewModel
@AssistedInject
constructor(
    @ShadeDisplayAware private val context: Context,
    @Background private val backgroundDispatcher: CoroutineDispatcher,
    private val scalarShadeInteractor: ScalarShadeInteractor,
    private val deviceItemInteractor: DeviceItemInteractor,
    private val deviceItemActionInteractor: DeviceItemActionInteractor,
    private val bluetoothStateInteractor: BluetoothStateInteractor,
    private val bluetoothDeviceMetadataInteractor: BluetoothDeviceMetadataInteractor,
    private val bluetoothController: BluetoothController,
    private val wiredAudioDeviceRepository: WiredAudioDeviceRepository,
    private val activityStarter: ActivityStarter,
    private val falsingInteractor: FalsingInteractor,
) : HydratedActivatable(enableEnqueuedActivations = true) {

    private val mode by scalarShadeInteractor.deviceCards.hydratedStateOf()

    private val devicesChanged: Flow<Unit> = conflatedCallbackFlow {
        val callback =
            object : BluetoothController.Callback {
                override fun onBluetoothStateChange(enabled: Boolean) {
                    trySend(Unit)
                }

                override fun onBluetoothDevicesChanged() {
                    trySend(Unit)
                }
            }
        bluetoothController.addCallback(callback)
        awaitClose { bluetoothController.removeCallback(callback) }
    }

    private val isEnabled: Flow<Boolean> =
        scalarShadeInteractor.deviceCards
            .map { it != ScalarShadeInteractor.DEVICE_CARDS_NONE }
            .distinctUntilChanged()

    private val bluetoothCards: Flow<List<ScalarDeviceCard>> =
        isEnabled
            .flatMapLatest { isEnabled ->
                if (isEnabled) {
                    deviceItemInteractor.deviceItemUpdate.onSubscription { fetchDevices() }
                } else {
                    flowOf(emptyList())
                }
            }
            .map { items -> items.filter { it.isShown() }.map { it.toCard() } }
            .flowOn(backgroundDispatcher)

    private val wiredCards: Flow<List<ScalarDeviceCard>> =
        wiredAudioDeviceRepository.wiredAudioDevice
            .map { devices -> listOfNotNull(devices.toCard()) }
            .flowOn(backgroundDispatcher)

    private val allCards: List<ScalarDeviceCard>? by
        combine(wiredCards, bluetoothCards) { wired, bluetooth -> wired + bluetooth }
            .distinctUntilChanged()
            .hydratedStateOf(initialValue = null)

    val cards: List<ScalarDeviceCard>
        get() =
            if (mode == ScalarShadeInteractor.DEVICE_CARDS_NONE) emptyList()
            else allCards.orEmpty()

    val isPairRowVisible: Boolean
        get() =
            mode == ScalarShadeInteractor.DEVICE_CARDS_CONNECTED_OR_PAIR &&
                allCards?.isEmpty() == true

    override suspend fun onActivated() {
        isEnabled
            .flatMapLatest { isEnabled ->
                if (isEnabled) {
                    merge(
                        devicesChanged,
                        deviceItemInteractor.deviceItemUpdateRequest,
                        bluetoothDeviceMetadataInteractor.metadataUpdate,
                        bluetoothStateInteractor.bluetoothStateUpdate.map {},
                    )
                } else {
                    emptyFlow()
                }
            }
            .collectLatest { fetchDevices() }
    }

    private suspend fun fetchDevices() {
        deviceItemInteractor.updateDeviceItems(
            context,
            DeviceFetchTrigger.BLUETOOTH_CALLBACK_RECEIVED,
        )
    }

    fun onCardClicked(card: ScalarDeviceCard) {
        falsingInteractor.runIfNotFalseTap {
            if (card.item != null) {
                enqueueOnActivatedScope {
                    deviceItemActionInteractor.onClick(card.item, dialog = null)
                }
            } else {
                openSoundSettings()
            }
        }
    }

    fun onCardLongClicked(card: ScalarDeviceCard) {
        val item = card.item
        if (item == null) {
            openSoundSettings()
        } else {
            enqueueOnActivatedScope {
                deviceItemActionInteractor.onActionIconClick(item) { start(it) }
            }
        }
    }

    fun onPairClicked() {
        falsingInteractor.runIfNotFalseTap { start(Intent(ACTION_PAIR_NEW_DEVICE)) }
    }

    fun onPairDismissed() {
        falsingInteractor.runIfNotFalseTap {
            enqueueOnActivatedScope { scalarShadeInteractor.hidePairRow() }
        }
    }

    private fun openSoundSettings() = start(Intent(Settings.ACTION_SOUND_SETTINGS))

    private fun start(intent: Intent) {
        activityStarter.postStartActivityDismissingKeyguard(intent, 0)
    }

    private fun DeviceItem.isShown(): Boolean =
        type == DeviceItemType.ACTIVE_MEDIA_BLUETOOTH_DEVICE ||
            type == DeviceItemType.AVAILABLE_MEDIA_BLUETOOTH_DEVICE ||
            type == DeviceItemType.CONNECTED_BLUETOOTH_DEVICE

    private fun DeviceItem.toCard() =
        ScalarDeviceCard(
            key = cachedBluetoothDevice.address,
            name = deviceName,
            icon = iconWithDescription?.first,
            battery = cachedBluetoothDevice.batteryLevel()?.let { Utils.formatPercentage(it) },
            item = this,
        )

    private fun List<AudioDeviceInfo>.toCard(): ScalarDeviceCard? {
        val device = firstOrNull { it.type in HEADSET_TYPES } ?: return null
        val isUsb = device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        return ScalarDeviceCard(
            key = WIRED_KEY,
            name =
                device.productName?.toString()?.takeIf { isUsb && it.isNotBlank() }
                    ?: context.getString(R.string.scalar_wired_headset),
            icon = context.getDrawable(R.drawable.ic_headset),
            battery = null,
            item = null,
        )
    }

    private fun CachedBluetoothDevice.batteryLevel(): Int? {
        val level =
            if (refactorBatteryLevelDisplay()) {
                batteryLevelsInfo?.overallBatteryLevel ?: BluetoothDevice.BATTERY_LEVEL_UNKNOWN
            } else {
                BluetoothUtils.getIntMetaData(device, BluetoothDevice.METADATA_MAIN_BATTERY)
                    .takeIf { it > BluetoothUtils.META_INT_ERROR }
                    ?: minBatteryLevelWithMemberDevices
            }
        return level.takeIf { it > BluetoothDevice.BATTERY_LEVEL_UNKNOWN }
    }

    @AssistedFactory
    interface Factory {
        fun create(): ScalarDevicesViewModel
    }

    private companion object {
        const val WIRED_KEY = "wired"
        const val ACTION_PAIR_NEW_DEVICE = "android.settings.BLUETOOTH_PAIRING_SETTINGS"
        val HEADSET_TYPES =
            setOf(
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET,
            )
    }
}
