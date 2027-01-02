/*
 * SPDX-FileCopyrightText: 2027 Project Scalar
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settingslib.widget

import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView

internal class EdgeToEdgeListHelper(private val list: RecyclerView) : View.OnLayoutChangeListener {
    private var extension = 0
    private var listPadding = list.paddingBottom

    private val update = Runnable {
        val params = list.layoutParams as? MarginLayoutParams ?: return@Runnable
        val newExtension = navigationBarOverlap()
        if (!needsUpdate(newExtension)) return@Runnable
        params.bottomMargin += extension - newExtension
        listPadding = basePadding() + newExtension
        extension = newExtension
        list.clipToPadding = false
        list.setPadding(list.paddingLeft, list.paddingTop, list.paddingRight, listPadding)
        list.layoutParams = params
    }

    fun attach() = list.addOnLayoutChangeListener(this)

    override fun onLayoutChange(
        view: View,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        oldLeft: Int,
        oldTop: Int,
        oldRight: Int,
        oldBottom: Int,
    ) {
        if (needsUpdate(navigationBarOverlap())) {
            list.removeCallbacks(update)
            list.post(update)
        }
    }

    private fun basePadding() =
        if (list.paddingBottom == listPadding) listPadding - extension else list.paddingBottom

    private fun needsUpdate(newExtension: Int) =
        newExtension != extension || (extension > 0 && list.paddingBottom != listPadding)

    private fun navigationBarOverlap(): Int {
        val content = list.rootView.findViewById<View>(android.R.id.content) ?: return 0
        val insets = ViewCompat.getRootWindowInsets(list) ?: return extension
        val navigationBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        return minOf(content.paddingBottom, navigationBar)
    }
}
