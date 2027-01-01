/*
 * SPDX-FileCopyrightText: 2027 Project Scalar
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.statusbar.gesture

import android.content.Context
import android.graphics.PointF
import android.util.SparseArray
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import android.view.MotionEvent.ACTION_CANCEL
import android.view.MotionEvent.ACTION_DOWN
import android.view.MotionEvent.ACTION_MOVE
import android.view.MotionEvent.ACTION_POINTER_DOWN
import android.view.MotionEvent.ACTION_POINTER_UP
import android.view.MotionEvent.ACTION_UP
import android.view.ViewConfiguration
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import javax.inject.Inject
import kotlin.math.abs

/**
 * Detects three fingers that land together and swipe down anywhere on the screen.
 *
 * Touches stay with the app until all three fingers clearly move down, so that taps and games which
 * use several fingers are left alone. From there on the app gets a cancel.
 */
@SysUISingleton
class ThreeFingerSwipeDownDetector
@Inject
constructor(@Application private val context: Context) :
    GenericGestureDetector(
        ThreeFingerSwipeDownDetector::class.simpleName!!,
        context.displayId,
        context,
    ) {

    private enum class State {
        /** No touch, or one that can't become the gesture anymore. */
        IDLE,
        /** Less than three fingers so far. */
        LANDING,
        /** Three fingers are down, the app still gets them. */
        TRACKING,
        /** The touch is ours. */
        CLAIMED,
    }

    private var state = State.IDLE
    private val starts = SparseArray<PointF>(FINGERS)
    private var claimDistance = 0f
    private var swipeDistance = 0f

    override fun onInputEvent(ev: InputEvent) {
        if (ev !is MotionEvent || !ev.isFromSource(InputDevice.SOURCE_TOUCHSCREEN)) return
        when (ev.actionMasked) {
            ACTION_DOWN -> state = State.LANDING
            ACTION_POINTER_DOWN -> onFingerLanded(ev)
            ACTION_MOVE -> onMove(ev)
            ACTION_POINTER_UP,
            ACTION_UP,
            ACTION_CANCEL -> state = State.IDLE
        }
    }

    private fun onFingerLanded(ev: MotionEvent) {
        if (state != State.LANDING || ev.eventTime - ev.downTime > LANDING_TIMEOUT_MS) {
            state = State.IDLE
            return
        }
        if (ev.pointerCount < FINGERS) return
        starts.clear()
        for (i in 0 until ev.pointerCount) {
            starts.put(ev.getPointerId(i), PointF(ev.getX(i), ev.getY(i)))
        }
        claimDistance = 2f * ViewConfiguration.get(context).scaledTouchSlop
        swipeDistance = SWIPE_DISTANCE_DP * context.resources.displayMetrics.density
        state = State.TRACKING
    }

    private fun onMove(ev: MotionEvent) {
        if (state != State.TRACKING && state != State.CLAIMED) return
        val distance = slowestFingerDistance(ev)
        if (state == State.TRACKING && distance > claimDistance) {
            pilferPointers()
            state = State.CLAIMED
        }
        if (state == State.CLAIMED && distance > swipeDistance) {
            state = State.IDLE
            onGestureDetected(ev)
        }
    }

    /** How far down the slowest finger went, less what it drifted sideways. */
    private fun slowestFingerDistance(ev: MotionEvent): Float {
        var slowest = Float.MAX_VALUE
        for (i in 0 until ev.pointerCount) {
            val start = starts.get(ev.getPointerId(i)) ?: return 0f
            slowest = minOf(slowest, ev.getY(i) - start.y - abs(ev.getX(i) - start.x))
        }
        return slowest
    }

    private companion object {
        const val FINGERS = 3
        const val LANDING_TIMEOUT_MS = 300L
        const val SWIPE_DISTANCE_DP = 56f
    }
}
