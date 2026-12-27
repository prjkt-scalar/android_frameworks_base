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
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Draws a cover as a grid of dots, one for every pixel of the bitmap. */
class DotCoverDrawable(private val cover: Bitmap, background: Int) : Drawable() {

    private val shader =
        RuntimeShader(SHADER).apply {
            setInputShader(
                "cover",
                BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP),
            )
            setColorUniform("background", Color.valueOf(background))
        }
    private val paint = Paint().also { it.shader = shader }

    override fun draw(canvas: Canvas) {
        shader.setFloatUniform("origin", bounds.left.toFloat(), bounds.top.toFloat())
        shader.setFloatUniform("pitch", bounds.width().toFloat() / cover.width)
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private companion object {
        private const val SHADER =
            """
            uniform shader cover;
            layout(color) uniform half4 background;
            uniform float2 origin;
            uniform float pitch;

            half4 main(float2 coord) {
                float2 position = (coord - origin) / pitch;
                float2 center = floor(position) + 0.5;
                half4 color = cover.eval(center);
                half3 difference = abs(color.rgb - background.rgb);
                float level = max(difference.r, max(difference.g, difference.b));
                float radius = mix(0.1, 0.44, level);
                float edge = (radius - distance(position, center)) * pitch;
                return mix(background, color, half(clamp(edge + 0.5, 0.0, 1.0)));
            }
            """
    }
}
