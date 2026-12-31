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
package de.lemke.oneuisample.ui.fragments

import androidx.annotation.CallSuper
import androidx.annotation.ColorInt
import androidx.preference.PreferenceFragmentCompat
import androidx.recyclerview.widget.RecyclerView
import dev.oneuiproject.oneui.delegates.FloatingScrollDelegate
import dev.oneuiproject.oneui.delegates.FloatingScrollDelegate.FloatingScrollHost
import dev.oneuiproject.oneui.delegates.FloatingScrollDelegate.ToolbarLayoutHost
import dev.oneuiproject.oneui.ktx.getRoundedCornerColor

/**
 * A [PreferenceFragmentCompat] whose list scrolls behind the floating bars of the page and ends above them. It leaves the
 * storage to the subclass, unlike the `DataStorePreferenceFragment` of the design library. Its activity must be a
 * [ToolbarLayoutHost], for example an `AbsFloatingScrollActivity`.
 */
abstract class FloatingPreferenceFragment :
    PreferenceFragmentCompat(),
    FloatingScrollHost {
    private val floatingScroll by lazy { FloatingScrollDelegate(this, requireActivity() as ToolbarLayoutHost) }

    @CallSuper
    override fun onResume() {
        super.onResume()
        // PreferenceFragmentCompat sets the adapter of its list in a posted message.
        requireView().post { if (isResumed) floatingScroll.bind() }
    }

    @CallSuper
    override fun onPause() {
        // The page stays on screen while the next one opens, so the list must not jump.
        floatingScroll.unbind(restorePadding = false)
        super.onPause()
    }

    @CallSuper
    override fun onDestroyView() {
        floatingScroll.unbind()
        super.onDestroyView()
    }

    override fun getScrollingView(): RecyclerView = listView

    override fun autoApplyBottomPadding(): Boolean = true

    @ColorInt
    override fun getFadingEdgeColor(): Int = requireContext().getRoundedCornerColor()
}
