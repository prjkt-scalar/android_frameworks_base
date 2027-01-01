/*
 * SPDX-FileCopyrightText: 2027 Project Scalar
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.screenshot

import android.os.Handler
import android.provider.Settings
import android.view.WindowManager.ScreenshotSource.SCREENSHOT_VENDOR_GESTURE
import com.android.internal.util.ScreenshotHelper
import com.android.systemui.CoreStartable
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.dagger.qualifiers.Main
import com.android.systemui.shared.settings.data.repository.SystemSettingsRepository
import com.android.systemui.statusbar.gesture.ThreeFingerSwipeDownDetector
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Takes a screenshot on a three finger swipe. Touches are only watched while it is turned on. */
@SysUISingleton
class ThreeFingerScreenshotStartable
@Inject
constructor(
    @Application private val scope: CoroutineScope,
    @Main private val handler: Handler,
    private val settings: SystemSettingsRepository,
    private val detector: ThreeFingerSwipeDownDetector,
    private val screenshotHelper: ScreenshotHelper,
) : CoreStartable {

    override fun start() {
        scope.launch {
            settings.boolSetting(Settings.System.THREE_FINGER_SCREENSHOT, false).collect { enabled ->
                if (enabled) {
                    detector.addOnGestureDetectedCallback(TAG) {
                        screenshotHelper.takeScreenshot(SCREENSHOT_VENDOR_GESTURE, handler, null)
                    }
                } else {
                    detector.removeOnGestureDetectedCallback(TAG)
                }
            }
        }
    }

    private companion object {
        const val TAG = "ThreeFingerScreenshot"
    }
}
