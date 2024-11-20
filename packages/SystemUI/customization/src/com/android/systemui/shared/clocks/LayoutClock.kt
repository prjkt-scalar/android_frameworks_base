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

package com.android.systemui.shared.clocks

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.android.systemui.customization.R

/** A clock whose faces are made from layouts. */
data class LayoutClock(
    val id: String,
    @StringRes val name: Int,
    @StringRes val description: Int,
    @DrawableRes val thumbnail: Int,
    @LayoutRes val smallLayout: Int,
    @LayoutRes val largeLayout: Int,
)

val LAYOUT_CLOCKS =
    listOf(
        LayoutClock(
            id = "STACK",
            name = R.string.clock_encode_name,
            description = R.string.clock_encode_description,
            thumbnail = R.drawable.clock_encode_thumbnail,
            smallLayout = R.layout.keyguard_clock_encode_small,
            largeLayout = R.layout.keyguard_clock_encode,
        ),
        LayoutClock(
            id = "WORD",
            name = R.string.clock_word_name,
            description = R.string.clock_word_description,
            thumbnail = R.drawable.clock_word_thumbnail,
            smallLayout = R.layout.keyguard_clock_word_small,
            largeLayout = R.layout.keyguard_clock_word,
        ),
    )
