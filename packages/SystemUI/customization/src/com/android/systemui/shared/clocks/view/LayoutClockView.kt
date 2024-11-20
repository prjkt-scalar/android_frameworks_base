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

import android.animation.ArgbEvaluator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.annotation.LayoutRes
import com.android.systemui.plugins.keyguard.VPointF
import com.android.systemui.plugins.keyguard.VRectF
import kotlin.math.roundToInt

/** Shows the time with the text views of a layout. */
@SuppressLint("ViewConstructor")
class LayoutClockView(
    context: Context,
    @LayoutRes layoutId: Int,
    private val maxScale: Float,
) : FrameLayout(context) {

    private val colorEvaluator = ArgbEvaluator()
    private val baseSizes = mutableMapOf<View, BaseSize>()
    private val baseDensity = resources.displayMetrics.density

    var onViewBoundsChanged: ((VRectF) -> Unit)? = null
    var onViewMaxSizeChanged: ((VPointF) -> Unit)? = null

    var lockscreenColor = Color.WHITE
        set(value) {
            field = value
            updateColor()
        }

    var aodColor = Color.WHITE
        set(value) {
            field = value
            updateColor()
        }

    var dozeFraction = 0f
        set(value) {
            field = value
            updateColor()
        }

    init {
        inflate(context, layoutId, this)
        collectSizes(this)
        updateScale()
    }

    /** Fits the layout, which is made for a 360dp wide screen, to the current screen. */
    fun updateScale() {
        val config = resources.configuration
        val fit =
            minOf(
                (config.screenWidthDp - SIDE_MARGINS_DP) / LAYOUT_WIDTH_DP,
                config.screenHeightDp / LAYOUT_HEIGHT_DP,
                maxScale,
            )
        val scale = fit * resources.displayMetrics.density / baseDensity
        baseSizes.forEach { (view, size) ->
            val params = view.layoutParams as MarginLayoutParams
            if (size.width > 0) params.width = (size.width * scale).roundToInt()
            params.topMargin = (size.topMargin * scale).roundToInt()
            params.marginStart = (size.marginStart * scale).roundToInt()
            view.layoutParams = params
            (view as? TextView)?.setTextSize(TypedValue.COMPLEX_UNIT_PX, size.text * scale)
        }
    }

    fun refreshTime() {
        baseSizes.keys.forEach { view ->
            when (view) {
                is TextClock -> view.refreshTime()
                is WordClockView -> view.refreshTime()
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            onViewBoundsChanged?.invoke(
                VRectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
            )
            onViewMaxSizeChanged?.invoke(VPointF(width.toFloat(), height.toFloat()))
        }
    }

    private fun collectSizes(group: ViewGroup) {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            val params = child.layoutParams as MarginLayoutParams
            baseSizes[child] =
                BaseSize(
                    params.width,
                    params.topMargin,
                    params.marginStart,
                    (child as? TextView)?.textSize ?: 0f,
                )
            if (child is ViewGroup) collectSizes(child)
        }
    }

    private fun updateColor() {
        val color = colorEvaluator.evaluate(dozeFraction, lockscreenColor, aodColor) as Int
        baseSizes.keys.forEach { (it as? TextView)?.setTextColor(color) }
    }

    private data class BaseSize(
        val width: Int,
        val topMargin: Int,
        val marginStart: Int,
        val text: Float,
    )

    companion object {
        private const val SIDE_MARGINS_DP = 64
        private const val LAYOUT_WIDTH_DP = 296f
        private const val LAYOUT_HEIGHT_DP = 640f
    }
}
