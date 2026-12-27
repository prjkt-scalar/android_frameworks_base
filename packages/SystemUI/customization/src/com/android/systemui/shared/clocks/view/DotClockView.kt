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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.animation.AnimationUtils
import com.android.systemui.plugins.keyguard.VPointF
import com.android.systemui.plugins.keyguard.VRectF
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Draws the time on a grid of dots. */
@SuppressLint("ViewConstructor")
class DotClockView(context: Context, private val isLargeClock: Boolean) : View(context) {

    private class Pulse(val column: Float, val row: Float, val start: Long)

    private class Glyph(val columns: Int, vararg val rows: Int) {
        fun isLit(column: Int, row: Int) = rows[row] shr (columns - 1 - column) and 1 == 1
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colorEvaluator = ArgbEvaluator()
    private val audioManager = context.getSystemService(AudioManager::class.java)

    private var columns = 0
    private var rows = 0
    private var from = FloatArray(0)
    private var to = FloatArray(0)
    private var time = ""

    private var transition = TRANSITION_CASCADE
    private var morphStart = 0L
    private var pulse: Pulse? = null
    private var isMusicPlaying = false

    var onViewBoundsChanged: ((VRectF) -> Unit)? = null
    var onViewMaxSizeChanged: ((VPointF) -> Unit)? = null

    var lockscreenColor = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    var aodColor = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    var dozeFraction = 0f
        set(value) {
            field = value
            invalidate()
        }

    var pitch = 0f
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    private val playbackCallback =
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
                updateMusic(configs)
            }
        }

    fun setTime(value: String) {
        if (time == value) return
        time = value

        val lines = value.toGlyphLines()
        val newColumns = lines.maxOfOrNull { it.columnCount() } ?: 0
        val newRows = lines.size * GLYPH_ROWS + maxOf(0, lines.size - 1) * LINE_GAP
        val grid = FloatArray(newColumns * newRows)
        lines.forEachIndexed { line, glyphs ->
            var column = (newColumns - glyphs.columnCount()) / 2
            val top = line * (GLYPH_ROWS + LINE_GAP)
            for (glyph in glyphs) {
                for (row in 0 until GLYPH_ROWS) {
                    for (x in 0 until glyph.columns) {
                        if (glyph.isLit(x, row)) grid[(top + row) * newColumns + column + x] = 1f
                    }
                }
                column += glyph.columns + 1
            }
        }

        val isSameGrid = newColumns == columns && newRows == rows
        from = if (isSameGrid) to else grid
        to = grid
        columns = newColumns
        rows = newRows
        transition = getSetting(Settings.System.LOCKSCREEN_CLOCK_TRANSITION, TRANSITION_CASCADE)
        val isAnimated = isSameGrid && dozeFraction < 1f && transition != TRANSITION_NONE
        morphStart = if (isAnimated) now() else 0L
        if (!isSameGrid) requestLayout()
        invalidate()
    }

    fun animateCharge() {
        if (getSetting(Settings.System.LOCKSCREEN_CLOCK_CHARGE_WAVE, 1) != 0) {
            startPulse((columns - 1) / 2f, rows.toFloat())
        }
    }

    fun animateTap(x: Float, y: Float) {
        val size = dotPitch()
        if (size > 0f) startPulse((x - left(size)) / size, (y - top(size)) / size)
    }

    private fun startPulse(column: Float, row: Float) {
        pulse = Pulse(column, row, now())
        invalidate()
    }

    private fun updateMusic(configs: List<AudioPlaybackConfiguration>) {
        val isEnabled = getSetting(Settings.System.LOCKSCREEN_CLOCK_MUSIC_WAVE, 1) != 0
        val isPlaying =
            isEnabled &&
                configs.any {
                    it.isActive && it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA
                }
        if (isMusicPlaying != isPlaying) {
            isMusicPlaying = isPlaying
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        audioManager.registerAudioPlaybackCallback(
            playbackCallback,
            Handler(Looper.getMainLooper()),
        )
        updateMusic(audioManager.activePlaybackConfigurations)
    }

    override fun onDetachedFromWindow() {
        audioManager.unregisterAudioPlaybackCallback(playbackCallback)
        isMusicPlaying = false
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize((columns * pitch).toInt(), widthMeasureSpec),
            resolveSize((rows * pitch).toInt(), heightMeasureSpec),
        )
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

    override fun onDraw(canvas: Canvas) {
        val size = dotPitch()
        if (size <= 0f) return

        val now = now()
        val morphTime = if (morphStart == 0L) Float.MAX_VALUE else (now - morphStart).toFloat()
        val isMorphing = morphTime < MORPH_MS + STAGGER_MS * (columns + rows)
        if (!isMorphing) morphStart = 0L

        val currentPulse = pulse?.takeIf { now - it.start < PULSE_MS }
        pulse = currentPulse
        val hasMusicWave = isMusicPlaying && dozeFraction == 0f

        val left = left(size) + size / 2
        val top = top(size) + size / 2
        paint.color =
            colorEvaluator.evaluate(dozeFraction, lockscreenColor, aodColor) as Int
        val baseAlpha = paint.alpha

        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val index = row * columns + column
                val progress =
                    ((morphTime - STAGGER_MS * delayAt(column, row)) / MORPH_MS).coerceIn(0f, 1f)
                val lit = from[index] + (to[index] - from[index]) * progress
                val isFalling = transition == TRANSITION_RAIN && to[index] > from[index]
                val drop = if (isFalling) (1f - progress) * RAIN_ROWS else 0f

                var glow = 0f
                if (hasMusicWave) {
                    val phase = now % MUSIC_PERIOD_MS * TWO_PI / MUSIC_PERIOD_MS
                    glow = MUSIC_GLOW * (0.5f + 0.5f * sin(phase - column * 0.6f + row * 0.35f))
                }
                if (currentPulse != null) {
                    glow += currentPulse.glowAt(column, row, now)
                }

                val offRadius = OFF_RADIUS * (1f - dozeFraction) * (1f + 2f * glow)
                val onRadius = ON_RADIUS - (ON_RADIUS - AOD_RADIUS) * dozeFraction + 0.05f * glow
                val radius = min(MAX_RADIUS, offRadius + (onRadius - offRadius) * lit)
                if (radius <= 0f) continue

                val alpha = OFF_ALPHA + (1f - OFF_ALPHA) * maxOf(lit, min(1f, glow))
                paint.alpha = (baseAlpha * alpha).toInt()
                canvas.drawCircle(
                    left + column * size,
                    top + (row - drop) * size,
                    radius * size,
                    paint,
                )
            }
        }

        if (isMorphing || currentPulse != null) {
            postInvalidateOnAnimation()
        } else if (hasMusicWave && isVisibleToUser()) {
            postInvalidateDelayed(MUSIC_FRAME_MS)
        }
    }

    private fun delayAt(column: Int, row: Int): Float =
        when (transition) {
            TRANSITION_RIPPLE -> hypot(column - (columns - 1) / 2f, row - (rows - 1) / 2f)
            TRANSITION_RAIN -> row * 0.6f + column * 7 % 5 * 1.5f
            else -> (column + row).toFloat()
        }

    private fun Pulse.glowAt(column: Int, row: Int, now: Long): Float {
        val progress = (now - start) / PULSE_MS
        val distance = hypot(column - this.column, row - this.row)
        val offset = (distance - progress * (columns + rows)) / PULSE_WIDTH
        return exp(-offset * offset) * (1f - progress)
    }

    private fun dotPitch() =
        if (columns == 0) 0f else min(width.toFloat() / columns, height.toFloat() / rows)

    private fun left(size: Float) = if (isLargeClock) (width - columns * size) / 2 else 0f

    private fun top(size: Float) = (height - rows * size) / 2

    private fun now() = AnimationUtils.currentAnimationTimeMillis()

    private fun getSetting(name: String, default: Int) =
        Settings.System.getInt(context.contentResolver, name, default)

    private fun String.toGlyphLines(): List<List<Glyph>> {
        val lines = mutableListOf(mutableListOf<Glyph>())
        codePoints().forEach { codePoint ->
            val digit = Character.digit(codePoint, 10)
            when {
                digit >= 0 -> lines.last().add(DIGITS[digit])
                isLargeClock -> lines.add(mutableListOf())
                else -> lines.last().add(COLON)
            }
        }
        return lines.filter { it.isNotEmpty() }
    }

    private fun List<Glyph>.columnCount() = sumOf { it.columns } + size - 1

    companion object {
        private const val TRANSITION_CASCADE = 0
        private const val TRANSITION_RIPPLE = 1
        private const val TRANSITION_RAIN = 2
        private const val TRANSITION_NONE = 3
        private const val RAIN_ROWS = 2.5f

        private const val GLYPH_ROWS = 7
        private const val LINE_GAP = 2

        private const val OFF_RADIUS = 0.09f
        private const val ON_RADIUS = 0.40f
        private const val AOD_RADIUS = 0.24f
        private const val MAX_RADIUS = 0.46f
        private const val OFF_ALPHA = 0.35f

        private const val MORPH_MS = 320f
        private const val STAGGER_MS = 14f
        private const val PULSE_MS = 1100f
        private const val PULSE_WIDTH = 2.2f

        private const val MUSIC_GLOW = 0.7f
        private const val MUSIC_PERIOD_MS = 2100L
        private const val TWO_PI = 6.2831855f
        private const val MUSIC_FRAME_MS = 33L

        private const val DIGIT_COLUMNS = 5

        // 5x7 font, one bitmask per row
        private val COLON = Glyph(1, 0x0, 0x0, 0x1, 0x0, 0x1, 0x0, 0x0)
        private val DIGITS =
            arrayOf(
                Glyph(DIGIT_COLUMNS, 0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x0E, 0x11, 0x01, 0x02, 0x04, 0x08, 0x1F),
                Glyph(DIGIT_COLUMNS, 0x0E, 0x11, 0x01, 0x06, 0x01, 0x11, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02),
                Glyph(DIGIT_COLUMNS, 0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x0E, 0x10, 0x10, 0x1E, 0x11, 0x11, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x1F, 0x01, 0x02, 0x04, 0x04, 0x04, 0x04),
                Glyph(DIGIT_COLUMNS, 0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E),
                Glyph(DIGIT_COLUMNS, 0x0E, 0x11, 0x11, 0x0F, 0x01, 0x01, 0x0E),
            )
    }
}
