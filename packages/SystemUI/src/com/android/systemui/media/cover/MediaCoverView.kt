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

package com.android.systemui.media.cover

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.animation.doOnEnd

/** Fills the screen with a square cover and fades between covers. */
class MediaCoverView(context: Context) : View(context) {

    private var cover: Drawable? = null
    private var previousCover: Drawable? = null

    private val fade =
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = FADE_MS
            addUpdateListener { invalidate() }
            doOnEnd {
                previousCover = null
                invalidate()
            }
        }

    fun setCover(drawable: Drawable?) {
        if (cover === drawable) return
        fade.cancel()
        previousCover = cover
        cover = drawable
        updateBounds()
        fade.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        updateBounds()
    }

    private fun updateBounds() {
        val size = maxOf(width, height)
        val left = (width - size) / 2
        val top = (height - size) / 2
        cover?.setBounds(left, top, left + size, top + size)
        previousCover?.setBounds(left, top, left + size, top + size)
    }

    override fun onDraw(canvas: Canvas) {
        val alpha = if (fade.isRunning) (fade.animatedFraction * 255).toInt() else 255
        previousCover?.let {
            it.alpha = if (cover == null) 255 - alpha else 255
            it.draw(canvas)
        }
        cover?.let {
            it.alpha = alpha
            it.draw(canvas)
        }
    }

    private companion object {
        private const val FADE_MS = 400L
    }
}
