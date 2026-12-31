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

import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.core.content.withStyledAttributes
import androidx.appcompat.R as appcompatR

/**
 * Gives this search field at the bottom of the page its normal color while the color palette of One UI is on. Call it from
 * `SearchModeListener.onSearchModeToggle`. Without it the field is white in dark mode, with pale text.
 */
fun SearchView.useSolidSearchPlate() {
    // The palette sets sesl_search_textfield_color to a white of 10 %, and SearchView makes it opaque.
    var color = appcompatR.color.sesl_search_view_bottom_background_color_dark
    context.withStyledAttributes(attrs = intArrayOf(appcompatR.attr.isLightTheme)) {
        if (getBoolean(0, false)) color = appcompatR.color.sesl_search_view_bottom_background_color
    }
    val plate = findViewById<View>(appcompatR.id.search_plate).background as? GradientDrawable
    plate?.setColor(context.getColor(color))
}
