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

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Looper
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.ui.AppPickerActivity
import dev.oneuiproject.oneui.layout.ToolbarLayout
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.appcompat.R as appcompatR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchViewUtilsTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    private lateinit var opened: SearchView

    private val listener =
        object : ToolbarLayout.SearchModeListener {
            override fun onSearchModeToggle(
                searchView: SearchView,
                isActive: Boolean,
            ) {
                opened = searchView
            }

            override fun onQueryTextSubmit(query: String?): Boolean = true

            override fun onQueryTextChange(newText: String?): Boolean = true
        }

    private fun withSearchView(block: SearchView.() -> Unit) {
        val intent = Intent(ApplicationProvider.getApplicationContext<HiltTestApplication>(), AppPickerActivity::class.java)
        ActivityScenario.launch<AppPickerActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<ToolbarLayout>(R.id.toolbar_layout).startSearchMode(listener)
                shadowOf(Looper.getMainLooper()).idle()
                opened.block()
            }
        }
    }

    private fun SearchView.plate(): View = findViewById(appcompatR.id.search_plate)

    private fun SearchView.paintPlateLikeThePalette() {
        plate().background.shouldBeInstanceOf<GradientDrawable>().setColor(PALETTE_WHITE)
        plateColor() shouldBe "fffcfcfc"
    }

    private fun SearchView.plateColor(): String {
        val picture = createBitmap(100, 100)
        plate().background.apply {
            setBounds(0, 0, 100, 100)
            draw(Canvas(picture))
        }
        return "%08x".format(picture.getPixel(50, 50))
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the white field of a color palette becomes dark gray in dark mode`() =
        withSearchView {
            paintPlateLikeThePalette()

            useSolidSearchPlate()

            plateColor() shouldBe "ff3a3a3d"
        }

    @Test
    fun `the field of a color palette gets its normal white in light mode`() =
        withSearchView {
            paintPlateLikeThePalette()

            useSolidSearchPlate()

            plateColor() shouldBe "fffcfcff"
        }

    @Test
    @Config(qualifiers = "+night")
    fun `the search field keeps its color without a color palette`() =
        withSearchView {
            plateColor() shouldBe "ff3a3a3d"

            useSolidSearchPlate()

            plateColor() shouldBe "ff3a3a3d"
        }

    @Test
    fun `a search field with an own background keeps it`() =
        withSearchView {
            background = ColorDrawable(Color.TRANSPARENT)

            useSolidSearchPlate()

            plateColor() shouldBe "00000000"
        }

    private companion object {
        const val PALETTE_WHITE = 0xFFFCFCFC.toInt()
    }
}
