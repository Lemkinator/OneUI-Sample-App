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

import android.app.Activity
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.bypassOobe
import de.lemke.oneuisample.data.UserSettings
import dev.oneuiproject.oneui.layout.ToolbarLayout.SearchModeOnBackBehavior.DISMISS
import dev.oneuiproject.oneui.layout.startSearchMode
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import javax.inject.Inject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE = "sw411dp-w411dp-h923dp"
private const val TABLET = "sw600dp-w600dp-h1024dp"
private const val CLICK_INTERVAL_MS = 600L

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityNavigationTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    @Inject
    lateinit var userSettings: UserSettings

    @Before
    fun setup() {
        hiltRule.inject()
        userSettings.bypassOobe()
    }

    @After
    fun restoreTouchMode() = InstrumentationRegistry.getInstrumentation().setInTouchMode(true)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun launch(block: ActivityScenario<MainActivity>.() -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            idle()
            // Robolectric's elapsedRealtime() starts below the 600 ms click interval.
            SystemClock.sleep(CLICK_INTERVAL_MS + 1)
            scenario.block()
        }
    }

    private fun launchActivity(block: (MainActivity) -> Unit) = launch { onActivity(block) }

    private val MainActivity.navHost: NavHostFragment
        get() = supportFragmentManager.findFragmentById(R.id.navigationHost) as NavHostFragment

    private val MainActivity.shownPage: String?
        get() =
            navHost.childFragmentManager.primaryNavigationFragment
                .shouldNotBeNull()
                .javaClass.simpleName

    private val MainActivity.tabLabels: List<String>
        get() =
            (0 until binding.bottomTab.tabCount).map {
                binding.bottomTab
                    .getTabAt(it)
                    .shouldNotBeNull()
                    .text
                    .toString()
            }

    private val MainActivity.selectedLabel: String
        get() = tabLabels[binding.bottomTab.selectedTabPosition]

    private val MainActivity.checkedRows: List<String>
        get() =
            listOf(R.id.design_dest, R.id.picker_dest, R.id.icons_dest, R.id.seek_bar_dest, R.id.settings_dest)
                .map { drawerItem(it) }
                .filter { it.isChecked }
                .map { it.title.toString() }

    private val MainActivity.startedClass: String?
        get() = shadowOf(this as Activity).nextStartedActivity?.component?.className

    private fun MainActivity.tapTab(id: Int) {
        binding.bottomTab
            .findTab(id)
            .shouldNotBeNull()
            .view
            .performClick()
        idle()
    }

    private fun MainActivity.tapRow(id: Int) {
        drawerItem(id).invoke()
        idle()
    }

    private fun MainActivity.shouldShow(
        tab: String,
        page: String,
    ) {
        selectedLabel shouldBe tab
        shownPage shouldBe page
    }

    // region phone

    @Test
    fun phone_hasNoDrawer() =
        launchActivity { activity ->
            activity.binding.drawerLayout.isDrawerLocked() shouldBe true
            activity.binding.drawerLayout.showNavigationButton shouldBe false
            activity.binding.drawerLayout.isOpen shouldBe false
            activity.binding.bottomTab.isVisible shouldBe true
        }

    @Test
    fun phone_tabsEndWithMore() =
        launchActivity { activity ->
            activity.tabLabels shouldBe listOf("Design", "Picker", "Icons", "More")
        }

    @Test
    @Config(qualifiers = "+de")
    fun phone_moreHasAGermanLabel() =
        launchActivity { activity ->
            activity.tabLabels.last() shouldBe "Mehr"
        }

    @Test
    fun phone_moreHoldsTheEntriesInOrder() =
        launchActivity { activity ->
            activity.touchMore().titles.take(8) shouldBe
                listOf(
                    "SeekBar",
                    "AppPicker",
                    "Pop-up Menu",
                    "Bottom Sheet",
                    "OOBE",
                    "Settings",
                    "About OneUI Sample",
                    "Custom About OneUI Sample",
                )
        }

    @Test
    fun touchOnMore_keepsThePageAndItsTab() =
        launchActivity { activity ->
            activity.tapTab(R.id.picker_dest)
            activity.touchMore()
            activity.shouldShow("Picker", "TabPickerFragment")
        }

    private fun shouldOpenTheEntries(openMore: (View) -> Unit) =
        launchActivity { activity ->
            activity.tapTab(R.id.picker_dest)
            openMore(activity.moreTab.view)
            idle()
            activity.shouldShow("Picker", "TabPickerFragment")
            shownGrids.single().titles.first() shouldBe "SeekBar"
        }

    @Test
    fun talkBackClickOnMore_opensTheSameEntries() =
        shouldOpenTheEntries { it.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null) }

    @Test
    fun enterKeyOnMore_opensTheSameEntries() {
        // The window takes over the touch mode as it opens.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        shouldOpenTheEntries { more ->
            more.requestFocus() shouldBe true
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { more.dispatchKeyEvent(KeyEvent(it, KeyEvent.KEYCODE_ENTER)) }
        }
    }

    @Test
    fun pageChange_whileMoreIsOpen_movesTheTabAndKeepsTheEntries() =
        launchActivity { activity ->
            val grid = activity.touchMore()
            activity.navHost.navController.navigate(R.id.icons_dest)
            idle()
            activity.shouldShow("Icons", "TabIconsFragment")
            grid.isShowing shouldBe true
            grid.tap("Settings")
            activity.startedClass shouldBe SettingsActivity::class.java.name
            grid.isShowing shouldBe false
            activity.shouldShow("Icons", "TabIconsFragment")
        }

    @Test
    fun doubleTapOnAnEntry_opensItOnce() =
        launchActivity { activity ->
            activity.tapEntry(R.id.seek_bar_dest, times = 2)
            activity.startedClass shouldBe SeekBarActivity::class.java.name
            activity.startedClass.shouldBeNull()
        }

    @Test
    fun tapOnATab_showsItsPage_andBackReturnsToTheFirst() =
        launchActivity { activity ->
            activity.tapTab(R.id.icons_dest)
            activity.shouldShow("Icons", "TabIconsFragment")
            activity.tapTab(R.id.picker_dest)
            activity.shouldShow("Picker", "TabPickerFragment")
            activity.onBackPressedDispatcher.onBackPressed()
            idle()
            activity.shouldShow("Design", "TabDesignFragment")
        }

    @Test
    fun tapOnATab_endsTheSearchMode() =
        launchActivity { activity ->
            activity.binding.drawerLayout.startSearchMode(DISMISS, onQuery = { _, _ -> true })
            idle()
            activity.tapTab(R.id.picker_dest)
            activity.binding.drawerLayout.isSearchMode shouldBe false
            activity.shouldShow("Picker", "TabPickerFragment")
        }

    @Test
    fun recreated_keepsThePageAndTheOpenEntries() =
        launch {
            onActivity { activity ->
                activity.tapTab(R.id.picker_dest)
                activity.touchMore()
            }
            recreate()
            idle()
            onActivity { activity ->
                activity.shouldShow("Picker", "TabPickerFragment")
                activity.tabLabels.last() shouldBe "More"
                activity.binding.drawerLayout.isDrawerLocked() shouldBe true
                shownGrids.single().tap("AppPicker")
                activity.startedClass shouldBe AppPickerActivity::class.java.name
            }
        }

    // endregion

    // region tablet

    @Test
    @Config(qualifiers = TABLET)
    fun tablet_hasTheDrawerAndNoTabBar() =
        launchActivity { activity ->
            activity.binding.drawerLayout.isDrawerLocked() shouldBe false
            activity.binding.bottomTab.isVisible shouldBe false
        }

    @Test
    @Config(qualifiers = TABLET)
    fun tablet_drawerSelectsThePages() =
        launchActivity { activity ->
            activity.checkedRows shouldBe listOf("Design")
            activity.tapRow(R.id.icons_dest)
            activity.checkedRows shouldBe listOf("Icons")
            activity.shownPage shouldBe "TabIconsFragment"
            activity.tapRow(R.id.icons_dest)
            activity.checkedRows shouldBe listOf("Icons")
            activity.onBackPressedDispatcher.onBackPressed()
            idle()
            activity.checkedRows shouldBe listOf("Design")
            activity.shownPage shouldBe "TabDesignFragment"
        }

    @Test
    @Config(qualifiers = TABLET)
    fun tablet_entryOfTheDrawerNeverBecomesTheSelectedPage() =
        launchActivity { activity ->
            activity.tapRow(R.id.seek_bar_dest)
            activity.startedClass shouldBe SeekBarActivity::class.java.name
            activity.checkedRows shouldBe listOf("Design")
        }

    @Test
    @Config(qualifiers = TABLET)
    fun tablet_searchModeLocksTheDrawerUntilItEnds() =
        launchActivity { activity ->
            val drawerLayout = activity.binding.drawerLayout
            drawerLayout.startSearchMode(DISMISS, onQuery = { _, _ -> true })
            idle()
            drawerLayout.isDrawerLocked() shouldBe true
            drawerLayout.endSearchMode()
            idle()
            drawerLayout.isDrawerLocked() shouldBe false
        }

    // endregion

    // region fold

    private fun fold(
        from: String,
        to: String,
        before: (MainActivity) -> Unit,
        after: (MainActivity) -> Unit,
    ) {
        val saved = Bundle()
        RuntimeEnvironment.setQualifiers(from)
        Robolectric.buildActivity(MainActivity::class.java).use { controller ->
            controller.setup()
            idle()
            before(controller.get())
            controller.saveInstanceState(saved)
        }
        RuntimeEnvironment.setQualifiers(to)
        Robolectric.buildActivity(MainActivity::class.java).use { controller ->
            controller.setup(saved)
            idle()
            after(controller.get())
        }
    }

    @Test
    fun foldedToAPhone_theOpenDrawerIsGoneAndThePageStays() =
        fold(
            from = TABLET,
            to = PHONE,
            before = { activity ->
                activity.tapRow(R.id.picker_dest)
                activity.binding.drawerLayout.setDrawerOpen(true, animate = false)
                idle()
                activity.binding.drawerLayout.isOpen shouldBe true
            },
            after = { activity ->
                activity.binding.drawerLayout.isOpen shouldBe false
                activity.binding.drawerLayout.isDrawerLocked() shouldBe true
                activity.shouldShow("Picker", "TabPickerFragment")
            },
        )

    @Test
    fun unfoldedToATablet_theOpenEntriesAreGoneAndThePageStays() =
        fold(
            from = PHONE,
            to = TABLET,
            before = { activity ->
                activity.tapTab(R.id.picker_dest)
                activity.touchMore()
            },
            after = { activity ->
                shownGrids shouldBe emptyList()
                activity.binding.bottomTab.isVisible shouldBe false
                activity.checkedRows shouldBe listOf("Picker")
                activity.shownPage shouldBe "TabPickerFragment"
            },
        )

    // endregion
}
