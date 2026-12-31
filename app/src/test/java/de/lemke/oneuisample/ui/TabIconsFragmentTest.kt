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

import android.app.Application
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.Menu
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.longClick
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.action.ViewActions.swipeRight
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.bypassOobe
import de.lemke.oneuisample.data.UserSettings
import de.lemke.oneuisample.ui.fragments.TabIconsFragment
import de.lemke.oneuisample.ui.util.IconAdapter
import dev.oneuiproject.oneui.layout.DrawerLayout
import dev.oneuiproject.oneui.layout.ToolbarLayout
import dev.oneuiproject.oneui.widget.RadioItemViewGroup
import dev.oneuiproject.oneui.widget.SwitchItemView
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.fakes.RoboMenuItem
import org.robolectric.shadows.ShadowDialog
import com.google.android.material.R as MaterialR
import dev.oneuiproject.oneui.design.R as designR

private fun View.findSearchView(): SearchView? =
    this as? SearchView ?: (this as? ViewGroup)?.children?.firstNotNullOfOrNull { it.findSearchView() }

private fun View.findByTitle(title: String): View? =
    if (tooltipText?.toString() == title || contentDescription?.toString() == title) {
        this
    } else {
        (this as? ViewGroup)?.children?.firstNotNullOfOrNull { it.findByTitle(title) }
    }

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabIconsFragmentTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    private val context get() = ApplicationProvider.getApplicationContext<Application>()

    @Inject
    lateinit var userSettings: UserSettings

    @Before
    fun setup() {
        hiltRule.inject()
        userSettings.bypassOobe()
    }

    private fun withFragment(block: TabIconsFragment.() -> Unit) {
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                (activity.supportFragmentManager.findFragmentById(R.id.navigationHost) as NavHostFragment)
                    .navController
                    .navigate(R.id.icons_dest)
            }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                val fragment =
                    (activity.supportFragmentManager.findFragmentById(R.id.navigationHost) as NavHostFragment)
                        .childFragmentManager
                        .primaryNavigationFragment as? TabIconsFragment
                requireNotNull(fragment) { "TabIconsFragment was not displayed" }.block()
            }
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun withIconsScreen(block: ActivityScenario<MainActivity>.() -> Unit) {
        ActivityScenario.launch<MainActivity>(Intent(context, MainActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                (activity.supportFragmentManager.findFragmentById(R.id.navigationHost) as NavHostFragment)
                    .navController
                    .navigate(R.id.icons_dest)
            }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.block()
        }
    }

    private fun ActivityScenario<MainActivity>.snackbarTextAfterSwipe(): String? {
        var text: String? = null
        repeat(SWIPE_SETTLE_STEPS) { _ ->
            if (text == null) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SWIPE_SETTLE_STEP_MS))
                onActivity { text = it.findViewById<TextView>(MaterialR.id.snackbar_text)?.text?.toString() }
            }
        }
        return text
    }

    private fun TabIconsFragment.snackbarText(): String? {
        shadowOf(Looper.getMainLooper()).idle()
        return requireActivity().findViewById<TextView>(MaterialR.id.snackbar_text)?.text?.toString()
    }

    private fun TabIconsFragment.iconList() = requireView().findViewById<RecyclerView>(R.id.iconList)

    private fun TabIconsFragment.adapter() = iconList().adapter as IconAdapter

    /**
     * `ListAdapter.submitList` diffs on a real background thread and posts the result to the main looper, so the
     * virtual-time looper cannot advance it. Drain the looper until the adapter has committed the new list.
     */
    private fun TabIconsFragment.awaitListCommit(isCommitted: (IconAdapter) -> Boolean) {
        val deadline = System.nanoTime() + LIST_COMMIT_TIMEOUT_NANOS
        shadowOf(Looper.getMainLooper()).idle()
        while (!isCommitted(adapter())) {
            check(System.nanoTime() < deadline) { "The icon list was not committed within the timeout" }
            Thread.sleep(LIST_COMMIT_POLL_MS)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun listAndIndexScroll_endAboveTheBottomTabs() {
        withFragment {
            val tabs = requireActivity().findViewById<View>(R.id.bottomTab)
            val indexScroll = requireView().findViewById<View>(R.id.iconIndexScroll)
            (iconList().paddingBottom >= tabs.height) shouldBe true
            (indexScroll.bottomOnScreen() < tabs.bottomOnScreen() - tabs.height) shouldBe true
        }
    }

    private fun View.bottomOnScreen() = IntArray(2).also(::getLocationOnScreen)[1] + height

    private fun TabIconsFragment.drawer() = requireActivity().findViewById<DrawerLayout>(R.id.drawerLayout)

    private fun TabIconsFragment.menu(itemId: Int): Boolean =
        requireActivity().onMenuItemSelected(Window.FEATURE_OPTIONS_PANEL, RoboMenuItem(itemId))

    private fun TabIconsFragment.searchView(): SearchView =
        requireActivity().findViewById<View>(android.R.id.content).findSearchView().shouldNotBeNull()

    private fun TabIconsFragment.actionModeMenu() = requireActivity().findViewById<Toolbar>(designR.id.tbl_action_mode_toolbar).menu

    private fun TabIconsFragment.actionModeItem(title: String): View =
        requireActivity().findViewById<View>(android.R.id.content).findByTitle(title).shouldNotBeNull()

    private fun TabIconsFragment.itemView(position: Int): View {
        shadowOf(Looper.getMainLooper()).idle()
        return iconList().findViewHolderForAdapterPosition(position).shouldNotBeNull().itemView
    }

    private fun TabIconsFragment.startActionMode() {
        shadowOf(Looper.getMainLooper()).idle()
        onView(withText(adapter().getItemByPosition(0).name)).perform(longClick())
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun TabIconsFragment.selectedPositions(): List<Int> {
        shadowOf(Looper.getMainLooper()).idle()
        return (0 until adapter().itemCount).filter { adapter().isSelected(adapter().getItemId(it)) }
    }

    private fun TabIconsFragment.longClickWithoutFinger(position: Int) {
        itemView(position).performAccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK, null) shouldBe true
    }

    private fun TabIconsFragment.holdEnter(position: Int) {
        val row = itemView(position)
        row.isFocusableInTouchMode = true
        row.requestFocus() shouldBe true
        row.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        idleForLongPress()
        row.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun idleForLongPress() {
        val timeout = ViewConfiguration.getTapTimeout() + ViewConfiguration.getLongPressTimeout()
        shadowOf(Looper.getMainLooper()).idleFor(timeout.toLong(), TimeUnit.MILLISECONDS)
    }

    private fun TabIconsFragment.touch(
        action: Int,
        position: Int,
        downTime: Long,
    ) {
        val row = itemView(position)
        val x = row.left + row.width / 2f
        val y = row.top + row.height / 2f
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        iconList().dispatchTouchEvent(event)
        event.recycle()
    }

    private fun TabIconsFragment.tap(position: Int) {
        val downTime = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, position, downTime)
        touch(MotionEvent.ACTION_UP, position, downTime)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun TabIconsFragment.dragWithFinger(
        from: Int,
        to: Int,
        holdFirst: Boolean,
    ) {
        val downTime = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, from, downTime)
        if (holdFirst) idleForLongPress()
        touch(MotionEvent.ACTION_MOVE, to, downTime)
        touch(MotionEvent.ACTION_UP, to, downTime)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun latestDialog(): AlertDialog = ShadowDialog.getLatestDialog() as AlertDialog

    private fun TabIconsFragment.openSettingsDialog(): AlertDialog {
        menu(R.id.menu_item_settings) shouldBe true
        shadowOf(Looper.getMainLooper()).idle()
        return latestDialog()
    }

    private fun AlertDialog.pressApply() {
        getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun menu_search_startsSearchMode() {
        withFragment {
            menu(R.id.menu_item_search) shouldBe true
            drawer().isSearchMode shouldBe true
        }
    }

    @Test
    fun menu_settings_showsTheSettingsDialog() {
        withFragment {
            openSettingsDialog().findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!.text.toString() shouldBe "Settings"
        }
    }

    @Test
    fun menu_unknownItem_isNotHandled() {
        withFragment { menu(UNKNOWN_ITEM_ID) shouldBe false }
    }

    @Test
    fun search_submit_storesTheQuery() {
        withFragment {
            menu(R.id.menu_item_search)
            searchView().setQuery("query", true)
            userSettings.search shouldBe "query"
        }
    }

    @Test
    fun search_typing_storesTheQuery() {
        withFragment {
            menu(R.id.menu_item_search)
            searchView().setQuery("change", false)
            userSettings.search shouldBe "change"
        }
    }

    @Test
    fun search_clearing_storesAnEmptyQuery() {
        withFragment {
            menu(R.id.menu_item_search)
            searchView().setQuery("change", false)
            searchView().setQuery("", false)
            userSettings.search shouldBe ""
        }
    }

    @Test
    fun search_started_restoresThePreviousQueryAndMarksSearchActive() {
        userSettings.search = "prev"
        withFragment {
            menu(R.id.menu_item_search)
            searchView().query.toString() shouldBe "prev"
            userSettings.searchActive shouldBe true
        }
    }

    @Test
    fun search_ended_marksSearchInactive() {
        withFragment {
            menu(R.id.menu_item_search)
            drawer().endSearchMode()
            shadowOf(Looper.getMainLooper()).idle()
            userSettings.searchActive shouldBe false
        }
    }

    @Test
    fun search_overflowButton_opensTheFilterDialog() {
        withFragment {
            menu(R.id.menu_item_search)
            searchView().findViewById<View>(androidx.appcompat.R.id.search_more_btn).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            latestDialog().findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!.text.toString() shouldBe "Search Filter"
        }
    }

    @Test
    fun list_withoutSearch_showsEveryIcon() {
        withFragment {
            shadowOf(Looper.getMainLooper()).idle()
            iconList().isVisible shouldBe true
            requireView().findViewById<View>(R.id.noEntryScrollView).isVisible shouldBe false
            adapter().itemCount shouldBe ALL_ICON_COUNT
        }
    }

    @Test
    fun list_withMatchingSearch_showsOnlyMatches() {
        withFragment {
            userSettings.searchActive = true
            userSettings.search = "settings"
            awaitListCommit { it.itemCount == 3 }
            adapter().itemCount shouldBe 3
            adapter().getItemByPosition(0).name shouldBe "page_settings"
        }
    }

    @Test
    fun list_withoutMatch_showsNoEntryView() {
        withFragment {
            userSettings.searchActive = true
            userSettings.search = NO_MATCH_QUERY
            shadowOf(Looper.getMainLooper()).runToEndOfTasks()
            requireView().findViewById<View>(R.id.noEntryScrollView).isVisible shouldBe true
            iconList().isVisible shouldBe false
        }
    }

    @Test
    fun item_click_showsTheBeautifiedNameInASnackBar() {
        withFragment {
            itemView(0).performClick()
            snackbarText() shouldBe "360"
        }
    }

    @Test
    fun item_swipeLeft_showsTheRightToLeftSnackBar() {
        withIconsScreen {
            onView(withText("360")).perform(swipeLeft())
            snackbarTextAfterSwipe() shouldBe "360: Right to Left"
        }
    }

    @Test
    fun item_swipeRight_showsTheLeftToRightSnackBar() {
        withIconsScreen {
            onView(withText("360")).perform(swipeRight())
            snackbarTextAfterSwipe() shouldBe "360: Left to Right"
        }
    }

    @Test
    fun item_swipeInActionMode_showsNoSnackBar() {
        withIconsScreen {
            onView(withText("360")).perform(longClick())
            shadowOf(Looper.getMainLooper()).idle()
            onView(withText("360")).perform(swipeLeft())
            snackbarTextAfterSwipe() shouldBe null
        }
    }

    @Test
    fun item_longClick_startsActionModeAndClickTogglesSelection() {
        withFragment {
            startActionMode()
            drawer().isActionMode shouldBe true
            val itemId = adapter().getItemId(0)
            adapter().isSelected(itemId) shouldBe true
            itemView(0).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            adapter().isSelected(itemId) shouldBe false
            itemView(0).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            adapter().isSelected(itemId) shouldBe true
        }
    }

    @Test
    fun item_longClickWhileInActionMode_keepsTheActionMode() {
        withFragment {
            startActionMode()
            startActionMode()
            drawer().isActionMode shouldBe true
        }
    }

    @Test
    fun item_longClickWithoutFingerOnAnUntouchedList_selectsThatRow() {
        withFragment {
            longClickWithoutFinger(1)
            drawer().isActionMode shouldBe true
            selectedPositions() shouldBe listOf(1)
        }
    }

    @Test
    fun item_longClickWithoutFingerAfterATapOnAnotherRow_selectsOnlyTheClickedRow() {
        withFragment {
            tap(2)
            longClickWithoutFinger(0)
            selectedPositions() shouldBe listOf(0)
        }
    }

    @Test
    fun item_heldEnter_selectsTheFocusedRow() {
        withFragment {
            holdEnter(1)
            selectedPositions() shouldBe listOf(1)
        }
    }

    @Test
    fun item_longPressAndDragWithAFinger_selectsTheDraggedRows() {
        withFragment {
            dragWithFinger(from = 0, to = 1, holdFirst = true)
            selectedPositions() shouldBe listOf(0, 1)
        }
    }

    @Test
    fun item_swipeAfterALongClickWithoutFinger_doesNotSelectRows() {
        withFragment {
            tap(2)
            longClickWithoutFinger(0)
            dragWithFinger(from = 2, to = 1, holdFirst = false)
            selectedPositions() shouldBe listOf(0)
        }
    }

    @Test
    fun actionMode_selectAll_selectsEveryIcon() {
        withFragment {
            startActionMode()
            requireActivity().findViewById<View>(designR.id.tbl_action_mode_selectall).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val adapter = adapter()
            adapter.itemCount shouldBe ALL_ICON_COUNT
            (0 until adapter.itemCount).all { adapter.isSelected(adapter.getItemId(it)) } shouldBe true
        }
    }

    @Test
    fun actionMode_end_leavesSelectionMode() {
        withFragment {
            startActionMode()
            drawer().endActionMode()
            shadowOf(Looper.getMainLooper()).idle()
            drawer().isActionMode shouldBe false
            adapter().isActionMode shouldBe false
        }
    }

    @Test
    fun actionMode_menuItem1_showsSnackBarAndEndsActionMode() {
        withFragment {
            startActionMode()
            actionModeItem("Item 1").performClick()
            snackbarText() shouldBe "Menu item 1 selected"
            drawer().isActionMode shouldBe false
        }
    }

    @Test
    fun actionMode_menuItem2_showsSnackBarAndEndsActionMode() {
        withFragment {
            startActionMode()
            actionModeItem("Item 2").performClick()
            snackbarText() shouldBe "Menu item 2 selected"
            drawer().isActionMode shouldBe false
        }
    }

    @Test
    fun actionMode_menuItem3_showsSnackBarAndEndsActionMode() {
        withFragment {
            startActionMode()
            actionModeItem(getString(androidx.appcompat.R.string.abc_action_menu_overflow_description)).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            onView(withText("Item 3")).inRoot(isPlatformPopup()).perform(click())
            shadowOf(Looper.getMainLooper()).idle()
            snackbarText() shouldBe "Menu item 3 selected"
            drawer().isActionMode shouldBe false
        }
    }

    @Test
    fun actionMode_unknownMenuItem_keepsActionMode() {
        withFragment {
            startActionMode()
            actionModeMenu().add(Menu.NONE, UNKNOWN_ITEM_ID, Menu.NONE, "unknown")
            actionModeMenu().performIdentifierAction(UNKNOWN_ITEM_ID, 0)
            drawer().isActionMode shouldBe true
        }
    }

    @Test
    fun settingsDialog_dismissPreset_checksTheDismissRadio() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.Dismiss
        withFragment {
            openSettingsDialog().findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.checkedRadioButtonId shouldBe
                R.id.amsDismiss
        }
    }

    @Test
    fun settingsDialog_noDismissPreset_checksTheNoDismissRadio() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.NoDismiss
        withFragment {
            openSettingsDialog().findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.checkedRadioButtonId shouldBe R.id.amsNoDismiss
        }
    }

    @Test
    fun settingsDialog_concurrentPreset_checksTheConcurrentRadio() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.Concurrent(null)
        withFragment {
            openSettingsDialog().findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.checkedRadioButtonId shouldBe R.id.amsConcurrent
        }
    }

    @Test
    fun settingsDialog_dismissRadio_storesDismiss() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.NoDismiss
        withFragment {
            val dialog = openSettingsDialog()
            dialog.findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.check(R.id.amsDismiss)
            dialog.pressApply()
            userSettings.searchOnActionMode shouldBe ToolbarLayout.SearchOnActionMode.Dismiss
        }
    }

    @Test
    fun settingsDialog_noDismissRadio_storesNoDismiss() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.Dismiss
        withFragment {
            val dialog = openSettingsDialog()
            dialog.findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.check(R.id.amsNoDismiss)
            dialog.pressApply()
            userSettings.searchOnActionMode shouldBe ToolbarLayout.SearchOnActionMode.NoDismiss
        }
    }

    @Test
    fun settingsDialog_concurrentRadio_storesConcurrent() {
        userSettings.searchOnActionMode = ToolbarLayout.SearchOnActionMode.Dismiss
        withFragment {
            val dialog = openSettingsDialog()
            dialog.findViewById<RadioItemViewGroup>(R.id.amsOptions)!!.check(R.id.amsConcurrent)
            dialog.pressApply()
            userSettings.searchOnActionMode shouldBe ToolbarLayout.SearchOnActionMode.Concurrent(null)
        }
    }

    @Test
    fun settingsDialog_switches_areStoredOnApply() {
        userSettings.actionModeShowCancel = false
        userSettings.showIndexScroll = false
        userSettings.indexScrollShowLetters = false
        userSettings.indexScrollAutoHide = false
        withFragment {
            val dialog = openSettingsDialog()
            dialog.findViewById<SwitchItemView>(R.id.actionModeShowCancel)!!.isChecked = true
            dialog.findViewById<SwitchItemView>(R.id.showIndexScroll)!!.isChecked = true
            dialog.findViewById<SwitchItemView>(R.id.indexScrollShowLetters)!!.isChecked = true
            dialog.findViewById<SwitchItemView>(R.id.indexScrollAutoHide)!!.isChecked = true
            dialog.pressApply()
            listOf(
                userSettings.actionModeShowCancel,
                userSettings.showIndexScroll,
                userSettings.indexScrollShowLetters,
                userSettings.indexScrollAutoHide,
            ) shouldBe listOf(true, true, true, true)
        }
    }

    @Test
    fun settingsDialog_indexScrollSwitch_enablesTheSubOptions() {
        userSettings.showIndexScroll = false
        withFragment {
            val dialog = openSettingsDialog()
            dialog.findViewById<SwitchItemView>(R.id.indexScrollShowLetters)!!.isEnabled shouldBe false
            dialog.findViewById<SwitchItemView>(R.id.indexScrollAutoHide)!!.isEnabled shouldBe false
            dialog.findViewById<SwitchItemView>(R.id.showIndexScroll)!!.performClick()
            dialog.findViewById<SwitchItemView>(R.id.indexScrollShowLetters)!!.isEnabled shouldBe true
            dialog.findViewById<SwitchItemView>(R.id.indexScrollAutoHide)!!.isEnabled shouldBe true
            dialog.findViewById<SwitchItemView>(R.id.showIndexScroll)!!.performClick()
            dialog.findViewById<SwitchItemView>(R.id.indexScrollShowLetters)!!.isEnabled shouldBe false
        }
    }

    @Test
    fun indexScroll_setting_switchesBetweenIndexScrollAndFastScroller() {
        withFragment {
            userSettings.showIndexScroll = true
            shadowOf(Looper.getMainLooper()).idle()
            requireView().findViewById<View>(R.id.iconIndexScroll).isVisible shouldBe true
            iconList().seslIsFastScrollerEnabled() shouldBe false
            userSettings.showIndexScroll = false
            shadowOf(Looper.getMainLooper()).idle()
            iconList().seslIsFastScrollerEnabled() shouldBe true
        }
    }

    @Test
    fun multiSelectTip_withThreeIcons_isShownAfterTheDelay() {
        withFragment {
            shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS)
            shadowOf(RuntimeEnvironment.getApplication()).latestPopupWindow shouldNotBe null
        }
    }

    @Test
    fun multiSelectTip_withTooFewIcons_isNotShown() {
        withFragment {
            userSettings.searchActive = true
            userSettings.search = FEW_MATCHES_QUERY
            awaitListCommit { it.itemCount < ALL_ICON_COUNT }
            shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS)
            shadowOf(RuntimeEnvironment.getApplication()).latestPopupWindow shouldBe null
        }
    }

    @Test
    fun fab_click_showsTheTip() {
        withFragment {
            shadowOf(RuntimeEnvironment.getApplication()).latestPopupWindow shouldBe null
            requireView().findViewById<View>(R.id.fabIcons).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(RuntimeEnvironment.getApplication()).latestPopupWindow shouldNotBe null
        }
    }

    companion object {
        private const val UNKNOWN_ITEM_ID = 12345
        private const val SWIPE_SETTLE_STEPS = 30
        private const val SWIPE_SETTLE_STEP_MS = 100L
        private const val LIST_COMMIT_TIMEOUT_NANOS = 10_000_000_000L
        private const val LIST_COMMIT_POLL_MS = 1L
        private const val ALL_ICON_COUNT = 883
        private const val NO_MATCH_QUERY = "zzzzzz-no-icon-matches"
        private const val FEW_MATCHES_QUERY = "page_settings"
    }
}
