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

import android.os.SystemClock
import android.view.MenuItem
import androidx.appcompat.content.res.AppCompatResources
import de.lemke.oneuisample.ui.AboutActivity
import dev.oneuiproject.oneui.layout.NavDrawerLayout
import dev.oneuiproject.oneui.widget.AdaptiveCoordinatorLayout.Companion.ZERO_SIDE_INSET_STRATEGY
import dev.oneuiproject.oneui.R as iconsR

private const val SINGLE_CLICK_INTERVAL_MS = 600L

/** Sets up the drawer header button with an info icon navigating to [AboutActivity] and configures the nav rail. */
fun NavDrawerLayout.setupHeaderAndNavRail(aboutApp: String) {
    setHeaderButtonIcon(AppCompatResources.getDrawable(context, iconsR.drawable.ic_oui_info_outline))
    setHeaderButtonTooltip(aboutApp)
    setHeaderButtonOnClickListener { it.popOverOrStartActivity(AboutActivity::class.java) }
    setSideInsetStrategy(ZERO_SIDE_INSET_STRATEGY)
    closeNavRailOnBack = true
}

/**
 * Gives a large screen the drawer with its rail and a phone no drawer, where a menu holds the entries instead.
 * While search or action mode is active, the rail stays closed.
 * @return [NavDrawerLayout.isLargeScreenMode], so that the page shows its menu by the same value.
 */
fun NavDrawerLayout.setupAdaptiveNavigation(): Boolean {
    lockNavRailOnSearchMode = true
    lockNavRailOnActionMode = true
    if (isLargeScreenMode) {
        setDrawerEnabled(true)
    } else {
        post {
            setDrawerOpen(false, animate = false)
            setDrawerEnabled(false)
        }
    }
    return isLargeScreenMode
}

/** Wraps [listener] to ignore a selection right after the last one, preventing double-navigation. */
fun singleClick(listener: (MenuItem) -> Boolean): (MenuItem) -> Boolean {
    var lastClick = 0L
    return { item ->
        val currentTime = SystemClock.elapsedRealtime()
        if (currentTime - lastClick < SINGLE_CLICK_INTERVAL_MS) {
            false
        } else {
            lastClick = currentTime
            listener(item)
        }
    }
}
