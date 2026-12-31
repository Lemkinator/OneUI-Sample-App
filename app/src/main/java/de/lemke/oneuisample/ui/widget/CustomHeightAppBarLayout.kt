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
package de.lemke.oneuisample.ui.widget

import android.content.Context
import android.util.AttributeSet
import com.google.android.material.appbar.AppBarLayout

/** An [AppBarLayout] for a page that sets its own height with `seslSetCustomHeightProportion`. */
internal class CustomHeightAppBarLayout(
    context: Context,
    attrs: AttributeSet?,
) : AppBarLayout(context, attrs) {
    private var offset = 0

    init {
        // The first listener, so that CollapsingToolbarLayout already reads the new offset.
        addOnOffsetChangedListener(OnOffsetChangedListener { _, verticalOffset -> offset = verticalOffset })
    }

    /**
     * The stock answer is always true if the default height proportion of the screen is 0, which it is on low windows, also
     * when the page sets its own height. `CollapsingToolbarLayout` then hides the expanded header.
     */
    override fun seslIsCollapsed(): Boolean = height + offset <= seslGetCollapsedHeight()
}
