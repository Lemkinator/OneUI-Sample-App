/*
 * Copyright 2022-2026 Leonard Lemke
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.lemke.oneuisample.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.Px
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap

/** The icon shape of One UI. Its edges lie at [SQUIRCLE_START] and [SQUIRCLE_END]. */
private const val SQUIRCLE = "M99,50C99,6.935,77.063,1,50,1C22.935,1,1,6.935,1,50c0,43.063,21.935,49,49,49C77.063,99,99,93.063,99,50z"
private const val SQUIRCLE_START = 1f
private const val SQUIRCLE_END = 99f

/** The share of the shape that stays free on each side of an icon without layers. */
private const val PLATE_MARGIN = 1f / 6

/**
 * This app icon in the squircle shape of One UI, whatever shape the launcher uses. The layers of an [AdaptiveIconDrawable]
 * fill the shape. An icon without layers has its own outline, so it stands smaller on a white plate.
 */
fun Drawable.toSquircleBitmap(
    @Px size: Int,
): Bitmap {
    val square = createBitmap(size, size)
    val canvas = Canvas(square)
    if (this is AdaptiveIconDrawable) {
        setBounds(0, 0, size, size)
        background?.draw(canvas)
        foreground?.draw(canvas)
    } else {
        val margin = (size * PLATE_MARGIN).toInt()
        canvas.drawColor(Color.WHITE)
        setBounds(margin, margin, size - margin, size - margin)
        draw(canvas)
    }

    val shape = PathParser.createPathFromPathData(SQUIRCLE)
    val shapeBounds = RectF(SQUIRCLE_START, SQUIRCLE_START, SQUIRCLE_END, SQUIRCLE_END)
    val iconBounds = RectF(0f, 0f, size.toFloat(), size.toFloat())
    shape.transform(Matrix().apply { setRectToRect(shapeBounds, iconBounds, Matrix.ScaleToFit.FILL) })
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    return createBitmap(size, size).also { Canvas(it).drawPath(shape, paint) }
}
