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

package com.android.systemui.shared.clocks.view

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.compose.animation.scene.MovableElementContentScope
import com.android.compose.animation.scene.MovableElementKey
import com.android.systemui.customization.clocks.view.DefaultClockFaceLayout
import com.android.systemui.customization.clocks.view.DefaultClockFaceLayout.Companion.ClockElement
import com.android.systemui.plugins.keyguard.ui.clocks.ClockViewIds
import com.android.systemui.plugins.keyguard.ui.composable.elements.LockscreenElementKeys
import com.android.systemui.plugins.keyguard.ui.composable.elements.LockscreenScope

class DateAlignedClockFaceLayout(view: View, private val startPadding: Dp) :
    DefaultClockFaceLayout(view) {

    override val elements: List<ClockElement> by lazy {
        when (view.id) {
            ClockViewIds.LOCKSCREEN_CLOCK_VIEW_SMALL -> listOf(DateAlignedClockElement())
            else -> listOf(clockElement)
        }
    }

    private inner class DateAlignedClockElement : ClockElement() {
        override val context: Context = view.context

        override val key: MovableElementKey
            get() = LockscreenElementKeys.Clock.Small

        @Composable
        override fun LockscreenScope<MovableElementContentScope>.LockscreenElement() {
            invalidate =
                clockView(
                    view,
                    Modifier.wrapContentSize(Alignment.TopStart)
                        .padding(start = startPadding, bottom = DATE_SPACING)
                        .burnInAware(isClock = true)
                        .nonAuthUI(),
                )
        }
    }

    companion object {
        private val DATE_SPACING = 6.dp
    }
}
