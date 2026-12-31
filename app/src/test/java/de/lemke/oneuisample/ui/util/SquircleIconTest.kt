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
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SIZE = 1000
private const val MIDDLE = SIZE / 2

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SquircleIconTest {
    private val red = ColorDrawable(Color.RED)

    private fun Drawable.squircle(): Bitmap = toSquircleBitmap(SIZE)

    @Test
    fun `the background layer fills the squircle up to its edge`() {
        val icon = AdaptiveIconDrawable(red, ColorDrawable(Color.TRANSPARENT)).squircle()

        icon.getPixel(MIDDLE, 3) shouldBe Color.RED
        icon.getPixel(3, MIDDLE) shouldBe Color.RED
        icon.getPixel(SIZE - 4, MIDDLE) shouldBe Color.RED
        icon.getPixel(MIDDLE, SIZE - 4) shouldBe Color.RED
    }

    @Test
    fun `the shape is wider than a circle and has no square corners`() {
        val icon = AdaptiveIconDrawable(red, null).squircle()

        // 511 px from the middle: outside a circle with a radius of 500 px.
        icon.getPixel(170, 110) shouldBe Color.RED
        icon.getPixel(60, 60) shouldBe Color.TRANSPARENT
        icon.getPixel(SIZE - 61, SIZE - 61) shouldBe Color.TRANSPARENT
    }

    @Test
    fun `the foreground layer stands on the background layer`() {
        // A layer is 1.5 times as large as the icon, so this blue square covers its middle third.
        val icon = AdaptiveIconDrawable(red, InsetDrawable(ColorDrawable(Color.BLUE), 500)).squircle()

        icon.getPixel(MIDDLE, MIDDLE) shouldBe Color.BLUE
        icon.getPixel(MIDDLE, 100) shouldBe Color.RED
    }

    @Test
    fun `an adaptive icon without a background layer shows its foreground`() {
        AdaptiveIconDrawable(null, red).squircle().getPixel(MIDDLE, MIDDLE) shouldBe Color.RED
    }

    @Test
    fun `an icon without layers stands on a white squircle`() {
        val icon = red.squircle()

        icon.getPixel(MIDDLE, MIDDLE) shouldBe Color.RED
        icon.getPixel(MIDDLE, 100) shouldBe Color.WHITE
        icon.getPixel(0, 0) shouldBe Color.TRANSPARENT
    }
}
