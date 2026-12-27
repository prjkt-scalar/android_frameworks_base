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

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.provider.Settings
import androidx.core.graphics.scale
import androidx.core.view.isVisible
import com.android.app.tracing.coroutines.launchTraced as launch
import com.android.internal.graphics.ColorUtils
import com.android.settingslib.Utils
import com.android.systemui.CoreStartable
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.dagger.qualifiers.Application
import com.android.systemui.dagger.qualifiers.Background
import com.android.systemui.keyguard.domain.interactor.KeyguardTransitionInteractor
import com.android.systemui.keyguard.shared.model.KeyguardState
import com.android.systemui.media.NotificationMediaManager
import com.android.systemui.media.remedia.data.model.MediaDataUtils
import com.android.systemui.res.R
import com.android.systemui.scene.ui.view.WindowRootView
import com.android.systemui.shared.settings.data.repository.SystemSettingsRepository
import com.android.systemui.utils.coroutines.flow.conflatedCallbackFlow
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Shows the cover of the playing media behind the lock screen. */
@SysUISingleton
class MediaCoverStartable
@Inject
constructor(
    @Application private val applicationScope: CoroutineScope,
    @Background private val backgroundDispatcher: CoroutineDispatcher,
    private val windowRootView: WindowRootView,
    private val mediaManager: NotificationMediaManager,
    private val settingsRepository: SystemSettingsRepository,
    private val transitionInteractor: KeyguardTransitionInteractor,
) : CoreStartable {

    private data class Cover(val style: Int, val bitmap: Bitmap)

    override fun start() {
        val view = MediaCoverView(windowRootView.context).apply { isVisible = false }
        windowRootView.addView(view, 0)

        applicationScope.launch("MediaCoverStartable#alpha") {
            transitionInteractor.transitionValue(KeyguardState.LOCKSCREEN).collect {
                view.alpha = it
                view.isVisible = it > 0f
            }
        }
        applicationScope.launch("MediaCoverStartable#cover") {
            cover().collectLatest { cover ->
                val drawable = cover?.let { createDrawable(it) }
                if (cover != null) {
                    view.setRenderEffect(if (cover.style == STYLE_BLUR) BLUR else null)
                }
                view.setCover(drawable)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun cover(): Flow<Cover?> =
        settingsRepository
            .intSetting(Settings.System.LOCKSCREEN_MEDIA_COVER, STYLE_NONE)
            .distinctUntilChanged()
            .flatMapLatest { style ->
                if (style == STYLE_NONE) {
                    flowOf(null)
                } else {
                    playingBitmap().map { bitmap -> bitmap?.let { Cover(style, it) } }
                }
            }
            .distinctUntilChanged()

    private fun playingBitmap(): Flow<Bitmap?> = conflatedCallbackFlow {
        val listener =
            object : NotificationMediaManager.MediaListener {
                override fun onPrimaryMetadataOrStateChanged(metadata: MediaMetadata?, state: Int) {
                    val isPlaying =
                        MediaDataUtils.isPlayingState(state) ||
                            MediaDataUtils.isConnectingState(state)
                    trySend(if (isPlaying) metadata?.cover else null)
                }
            }
        mediaManager.addCallback(listener)
        awaitClose { mediaManager.removeCallback(listener) }
    }

    private val MediaMetadata.cover: Bitmap?
        get() =
            getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: getBitmap(MediaMetadata.METADATA_KEY_ART)

    private suspend fun createDrawable(cover: Cover): Drawable {
        val context = windowRootView.context
        val textColor = Utils.getColorAttrDefaultColor(context, R.attr.wallpaperTextColor)
        val background =
            if (ColorUtils.calculateLuminance(textColor) > 0.5) Color.BLACK else Color.WHITE
        return withContext(backgroundDispatcher) {
            val source = cover.bitmap
            val size = minOf(source.width, source.height)
            val square =
                Bitmap.createBitmap(
                    source,
                    (source.width - size) / 2,
                    (source.height - size) / 2,
                    size,
                    size,
                )
            when (cover.style) {
                STYLE_DOTS ->
                    DotCoverDrawable(square.scale(DOT_COUNT, DOT_COUNT), background).dim(background)
                STYLE_BLUR ->
                    BitmapDrawable(context.resources, square.scale(BLUR_SIZE, BLUR_SIZE))
                        .dim(background)
                else -> BitmapDrawable(context.resources, square).dim(background)
            }
        }
    }

    // Keeps the clock and notifications readable.
    private fun Drawable.dim(color: Int) = apply {
        colorFilter =
            BlendModeColorFilter(ColorUtils.setAlphaComponent(color, DIM_ALPHA), BlendMode.SRC_ATOP)
    }

    private companion object {
        private const val STYLE_NONE = 0
        private const val STYLE_BLUR = 2
        private const val STYLE_DOTS = 3

        private const val DOT_COUNT = 144
        private const val BLUR_SIZE = 128
        private const val DIM_ALPHA = 0x66

        private val BLUR = RenderEffect.createBlurEffect(120f, 120f, Shader.TileMode.CLAMP)
    }
}
