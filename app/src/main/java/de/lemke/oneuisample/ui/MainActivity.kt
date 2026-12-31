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
package de.lemke.oneuisample.ui

import android.content.Intent
import android.content.Intent.ACTION_SEARCH
import android.os.Bundle
import android.os.SystemClock
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import androidx.annotation.VisibleForTesting
import androidx.annotation.VisibleForTesting.Companion.PRIVATE
import androidx.appcompat.widget.PopupMenu
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.isVisible
import androidx.core.widget.SeslScrollable
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayout.OnTabSelectedListener
import dagger.hilt.android.AndroidEntryPoint
import de.lemke.oneuisample.BuildConfig.FIRST_RUN_SKIPPABLE
import de.lemke.oneuisample.BuildConfig.VERSION_CODE
import de.lemke.oneuisample.BuildConfig.VERSION_NAME
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.ActivityMainBinding
import de.lemke.oneuisample.domain.CheckAppStartUseCase
import de.lemke.oneuisample.openLeakCanary
import de.lemke.oneuisample.ui.fragments.BottomSheetFragment
import de.lemke.oneuisample.ui.util.onboardIfNeeded
import de.lemke.oneuisample.ui.util.popOverOrStartActivity
import de.lemke.oneuisample.ui.util.setupAdaptiveNavigation
import de.lemke.oneuisample.ui.util.setupHeaderAndNavRail
import de.lemke.oneuisample.ui.util.singleClick
import de.lemke.oneuisample.ui.util.suggestiveSnackBar
import dev.oneuiproject.oneui.app.AbsFloatingScrollActivity
import dev.oneuiproject.oneui.layout.ToolbarLayout
import dev.oneuiproject.oneui.layout.suggestion.ButtonData
import dev.oneuiproject.oneui.layout.suggestion.SuggestAppBarData
import dev.oneuiproject.oneui.navigation.setupNavigation
import javax.inject.Inject
import dev.oneuiproject.oneui.design.R as designR

@AndroidEntryPoint
class MainActivity : AbsFloatingScrollActivity() {
    internal lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var currentPage: NavDestination
    private val selectEntry = singleClick(::onNavigationItemSelected)

    @Inject
    lateinit var checkAppStart: CheckAppStartUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        onboardIfNeeded(checkAppStart, VERSION_CODE, VERSION_NAME, allowSkip = FIRST_RUN_SKIPPABLE) ?: return
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initNavigation()
    }

    override fun getLayout(): ToolbarLayout = binding.drawerLayout

    /** Null, because each tab brings its own list. */
    override fun getScrollingView(): SeslScrollable? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_SEARCH) binding.drawerLayout.setSearchQueryFromIntent(intent)
    }

    private fun openOOBEAndFinish() {
        startActivity(Intent(this@MainActivity, OOBEActivity::class.java))
        finish()
    }

    /** A tablet has the pages and the entries in its drawer, a phone has them in the tab bar. */
    private fun initNavigation() {
        val navHost = binding.navigationHost.getFragment<NavHostFragment>()
        navController = navHost.navController
        navController.addOnDestinationChangedListener { _, destination, _ -> currentPage = destination }
        binding.drawerLayout.setupHeaderAndNavRail(getString(R.string.about_app))
        binding.drawerLayout.setAppBarSuggestion(listOf(createSuggestion()), this)
        val hasDrawer = binding.drawerLayout.setupAdaptiveNavigation()
        binding.bottomTab.isVisible = !hasDrawer
        if (hasDrawer) initDrawer(navHost) else initTabs(navHost)
    }

    private fun initDrawer(navHost: NavHostFragment) {
        binding.drawerLayout.setupNavigation(binding.navigationView, navHost)
        // The library's own listener knows only the pages.
        binding.navigationView.setNavigationItemSelectedListener(::selectPageOrEntry)
    }

    private fun initTabs(navHost: NavHostFragment) {
        binding.drawerLayout.setupNavigation(binding.bottomTab, navHost)
        // The library's own listener knows only the pages.
        binding.bottomTab.setOnMenuItemClickListener(::selectPageOrEntry)
        binding.bottomTab.setOverflowTabLabel(getString(R.string.more))
        binding.bottomTab.addOnTabSelectedListener(
            object : OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    if (tab.id == designR.id.bottom_tab_menu_show_grid_dialog) openMore(tab.view)
                }

                override fun onTabUnselected(tab: TabLayout.Tab) { /* no-op */ }

                override fun onTabReselected(tab: TabLayout.Tab) { /* no-op */ }
            },
        )
    }

    /** Only a touch opens the entries behind More. A click, which TalkBack and a keyboard send, selects the tab instead. */
    private fun openMore(more: View) {
        binding.bottomTab.post {
            binding.bottomTab.setSelectedItem(currentPage.id)
            val now = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val touch = MotionEvent.obtain(now, now, action, 0f, 0f, 0)
                more.dispatchTouchEvent(touch)
                touch.recycle()
            }
        }
    }

    private fun selectPageOrEntry(item: MenuItem): Boolean {
        val page = navController.graph.findNode(item.itemId) ?: return selectEntry(item)
        if (page != currentPage) openPage(page)
        return true
    }

    private fun openPage(page: NavDestination) {
        binding.drawerLayout.endActionMode()
        binding.drawerLayout.endSearchMode()
        val options =
            navOptions {
                launchSingleTop = true
                restoreState = true
                popUpTo(navController.graph.startDestinationId) { saveState = true }
            }
        navController.navigate(page.id, null, options)
    }

    @VisibleForTesting(otherwise = PRIVATE)
    internal fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.oobe_dest -> openOOBEAndFinish()
            R.id.about_app_dest -> popOverOrStartActivity(AboutActivity::class.java)
            R.id.about_custom_dest -> popOverOrStartActivity(CustomAboutActivity::class.java)
            R.id.seek_bar_dest -> startActivity(Intent(this, SeekBarActivity::class.java))
            R.id.app_picker_dest -> startActivity(Intent(this, AppPickerActivity::class.java))
            R.id.settings_dest -> popOverOrStartActivity(SettingsActivity::class.java)
            R.id.bottom_sheet_dest -> BottomSheetFragment().show(supportFragmentManager, null)
            R.id.leaks_dest -> openLeakCanary()
            R.id.popup_menu -> openDrawerOrPopupMenu()
            else -> return false
        }
        return true
    }

    private fun openDrawerOrPopupMenu() {
        val drawerLayout = binding.drawerLayout
        when {
            !drawerLayout.isLargeScreenMode -> openPopupMenu(binding.bottomTab, offsetX = 0)
            drawerLayout.drawerOffset == 0f -> drawerLayout.setDrawerOpen(true)
            else -> openPopupMenu(binding.navigationView.findViewById(R.id.popup_menu), POPUP_MENU_OFFSET_X)
        }
    }

    private fun openPopupMenu(
        anchor: View,
        offsetX: Int,
    ) {
        PopupMenu(this, anchor).apply {
            seslSetOverlapAnchor(false)
            setForceShowIcon(true)
            seslSetOffset(offsetX, 0)
            inflate(R.menu.menu_popup)
            setOnMenuItemClickListener { menuItem -> onPopupMenuItemClicked(menuItem) }
            show()
        }
    }

    private fun onPopupMenuItemClicked(menuItem: MenuItem): Boolean {
        title = menuItem.title
        suggestiveSnackBar("${menuItem.title} clicked")
        return true
    }

    private fun createSuggestion() =
        SuggestAppBarData(
            title = getString(R.string.suggestion_title),
            buttons = listOf(ButtonData(getString(R.string.action_button)) { _, _ -> onSuggestActionButtonClicked() }),
        )

    private fun onSuggestActionButtonClicked() {
        suggestiveSnackBar(getString(R.string.action_button_clicked))
    }

    companion object {
        private const val POPUP_MENU_OFFSET_X = 140
    }
}
