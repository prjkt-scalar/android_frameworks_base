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

package com.android.systemui.shared.clocks.controller

import android.icu.util.TimeZone
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import androidx.compose.ui.unit.dp
import com.android.systemui.customization.R
import com.android.systemui.customization.clocks.ClockContext
import com.android.systemui.customization.clocks.DigitalTimeFormatter
import com.android.systemui.customization.clocks.R as clocksR
import com.android.systemui.plugins.keyguard.VRect
import com.android.systemui.plugins.keyguard.data.model.AlarmData
import com.android.systemui.plugins.keyguard.data.model.WeatherData
import com.android.systemui.plugins.keyguard.data.model.ZenData
import com.android.systemui.plugins.keyguard.ui.clocks.ClockAnimations
import com.android.systemui.plugins.keyguard.ui.clocks.ClockAxisStyle
import com.android.systemui.plugins.keyguard.ui.clocks.ClockConfig
import com.android.systemui.plugins.keyguard.ui.clocks.ClockController
import com.android.systemui.plugins.keyguard.ui.clocks.ClockEventListeners
import com.android.systemui.plugins.keyguard.ui.clocks.ClockEvents
import com.android.systemui.plugins.keyguard.ui.clocks.ClockFaceConfig
import com.android.systemui.plugins.keyguard.ui.clocks.ClockFaceController
import com.android.systemui.plugins.keyguard.ui.clocks.ClockFaceEvents
import com.android.systemui.plugins.keyguard.ui.clocks.ClockPositionAnimationArgs
import com.android.systemui.plugins.keyguard.ui.clocks.ClockViewIds
import com.android.systemui.plugins.keyguard.ui.clocks.ThemeConfig
import com.android.systemui.plugins.keyguard.ui.clocks.TimeFormatKind
import com.android.systemui.shared.clocks.DOT_CLOCK_ID
import com.android.systemui.shared.clocks.view.DateAlignedClockFaceLayout
import com.android.systemui.shared.clocks.view.DotClockView
import java.io.PrintWriter
import java.util.Locale

class DotClockController(private val clockCtx: ClockContext) : ClockController {
    private val timeFormatter =
        DigitalTimeFormatter("h:mm", clockCtx.timeKeeper, enableContentDescription = true)

    override val smallClock = DotClockFaceController(clockCtx, timeFormatter, isLargeClock = false)
    override val largeClock = DotClockFaceController(clockCtx, timeFormatter, isLargeClock = true)
    private val faces = listOf(smallClock, largeClock)

    override val config: ClockConfig by lazy {
        ClockConfig(
            DOT_CLOCK_ID,
            clockCtx.resources.getString(R.string.clock_dot_name),
            clockCtx.resources.getString(R.string.clock_dot_description),
        )
    }

    override val eventListeners = ClockEventListeners()

    override val events =
        object : ClockEvents {
            override fun onTimeZoneChanged(timeZone: TimeZone) {
                clockCtx.timeKeeper.timeZone = timeZone
                refreshTime()
            }

            override fun onTimeFormatChanged(formatKind: TimeFormatKind) {
                timeFormatter.formatKind = formatKind
                refreshTime()
            }

            override fun onLocaleChanged(locale: Locale) {
                timeFormatter.locale = locale
                refreshTime()
            }

            override fun onWeatherDataChanged(data: WeatherData) {}

            override fun onAlarmDataChanged(data: AlarmData) {}

            override fun onZenDataChanged(data: ZenData) {}
        }

    private fun refreshTime() = faces.forEach { it.events.onTimeTick() }

    override fun initialize(isDarkTheme: Boolean, dozeFraction: Float, foldFraction: Float) {
        faces.forEach { face ->
            val isLargeClock = face === largeClock
            face.view.onViewBoundsChanged = {
                eventListeners.fire { onBoundsChanged(it, isLargeClock) }
            }
            face.view.onViewMaxSizeChanged = {
                eventListeners.fire { onMaxSizeChanged(it, isLargeClock) }
            }
            face.events.onThemeChanged(face.theme.copy(isDarkTheme = isDarkTheme))
            face.animations.doze(dozeFraction)
            face.events.onTimeTick()
        }
        eventListeners.fire { onChangeComplete() }
    }

    override fun dump(pw: PrintWriter) {}
}

class DotClockFaceController(
    private val clockCtx: ClockContext,
    private val timeFormatter: DigitalTimeFormatter,
    isLargeClock: Boolean,
) : ClockFaceController {
    private val pitchScale = if (isLargeClock) LARGE_PITCH_SCALE else SMALL_PITCH_SCALE

    override val view =
        DotClockView(clockCtx.context, isLargeClock).apply {
            id =
                if (isLargeClock) ClockViewIds.LOCKSCREEN_CLOCK_VIEW_LARGE
                else ClockViewIds.LOCKSCREEN_CLOCK_VIEW_SMALL
            layoutParams =
                FrameLayout.LayoutParams(
                    WRAP_CONTENT,
                    WRAP_CONTENT,
                    if (isLargeClock) Gravity.CENTER else Gravity.TOP or Gravity.START,
                )
            pitch =
                pitchScale *
                    clockCtx.resources.getDimension(
                        if (isLargeClock) clocksR.dimen.large_clock_text_size
                        else clocksR.dimen.small_clock_text_size
                    )
        }

    override val layout = DateAlignedClockFaceLayout(view, DATE_ALIGN_PADDING)
    override val config = ClockFaceConfig()
    override var theme = ThemeConfig(isDarkTheme = true, clockCtx.settings.seedColor)

    override val events =
        object : ClockFaceEvents {
            override fun onTimeTick() {
                clockCtx.timeKeeper.updateTime()
                view.setTime(timeFormatter.getText())
                view.contentDescription = timeFormatter.getContentDescription()
            }

            override fun onThemeChanged(theme: ThemeConfig) {
                this@DotClockFaceController.theme = theme
                view.lockscreenColor = theme.getDefaultColor(clockCtx.context)
                view.aodColor = theme.getAodColor(clockCtx.context)
            }

            override fun onFontSettingChanged(fontSizePx: Float) {
                view.pitch = pitchScale * fontSizePx
            }

            override fun onTargetRegionChanged(targetRegion: VRect) {}

            override fun onSecondaryDisplayChanged(onSecondaryDisplay: Boolean) {}
        }

    override val animations =
        object : ClockAnimations {
            override fun enter() {}

            override fun doze(fraction: Float) {
                view.dozeFraction = fraction
            }

            override fun fold(fraction: Float) {}

            override fun charge() = view.animateCharge()

            override fun onPositionAnimated(anim: ClockPositionAnimationArgs) {}

            override fun onPickerCarouselSwiping(swipingFraction: Float) {}

            override fun onFidgetTap(x: Float, y: Float) = view.animateTap(x, y)

            override fun onFontAxesChanged(style: ClockAxisStyle) {}
        }

    companion object {
        private const val LARGE_PITCH_SCALE = 0.135f
        private const val SMALL_PITCH_SCALE = 0.085f
        private val DATE_ALIGN_PADDING = 10.dp
    }
}
