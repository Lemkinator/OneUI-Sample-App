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
import android.app.Application
import android.content.DialogInterface.BUTTON_POSITIVE
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.mikepenz.aboutlibraries.entity.Library
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.ItemLibraryBinding
import de.lemke.oneuisample.ui.fragments.LibraryDetailFragment
import dev.oneuiproject.oneui.layout.ToolbarLayout
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldStartWith
import java.time.Duration
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import androidx.appcompat.R as appcompatR

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibsActivityTest {
    private val controllers = mutableListOf<ActivityController<LibsActivity>>()

    // setDefaultNightMode is process-wide static state; any mode but FOLLOW_SYSTEM overrides the night qualifier.
    @Before
    fun setUp() = AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    @After
    fun tearDown() {
        controllers.forEach { it.close() }
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
    }

    @Test
    fun `shows the open source licenses title`() {
        val activity = launch().get()

        activity.isNightMode() shouldBe false
        activity.title() shouldBe "Open source licenses"
    }

    @Test
    @Config(qualifiers = "+night")
    fun `shows the open source licenses title in dark mode`() {
        val activity = launch().get()

        activity.isNightMode() shouldBe true
        activity.title() shouldBe "Open source licenses"
    }

    @Test
    fun `back button closes the screen`() {
        val activity = launch().get()

        activity
            .findViewById<ToolbarLayout>(R.id.toolbar_layout)
            .toolbar.children
            .filterIsInstance<ImageButton>()
            .first()
            .performClick()
        idle()

        activity.isFinishing shouldBe true
    }

    @Test
    fun `resting screen has no enabled back callback`() {
        launch().get().onBackPressedDispatcher.hasEnabledCallbacks() shouldBe false
    }

    @Test
    fun `lists the libraries of the generated licence file`() {
        val activity = launch().get()

        activity.libraries.size shouldBeGreaterThan 0
        activity.list.adapter!!.itemCount shouldBe activity.libraries.size
        activity.rows
            .first()
            .libraryName.text
            .toString() shouldBe activity.libraries.first().name
    }

    @Test
    fun `row shows name, author, description and summary`() {
        val activity = launch().get()

        val row = activity.rowAt(activity.libraries.indexOf(activity.aboutLibrariesCore()))

        row.libraryName.text.toString() shouldBe "AboutLibraries Core Library"
        row.libraryAuthor.text.toString() shouldBe "Mike Penz"
        row.libraryDescription.text.toString() shouldStartWith "AboutLibraries automatically detects all dependencies"
        row.librarySummary.text.toString() shouldEndWith "Apache License 2.0"
    }

    @Test
    fun `row hides the lines a library has no text for`() {
        val activity = launch().get()
        val bare = activity.libraries.first { it.description.isNullOrBlank() }

        val row = activity.rowAt(activity.libraries.indexOf(bare))

        row.libraryDescription.isVisible shouldBe false
        row.librarySummary.isVisible shouldBe true
    }

    @Test
    fun `tap opens the detail of the library`() {
        val activity = launch().get()

        val dialog = activity.open(activity.aboutLibrariesCore())

        dialog.title() shouldBe "AboutLibraries Core Library"
        dialog.text(R.id.library_description) shouldStartWith "AboutLibraries automatically detects all dependencies"
        dialog.text(R.id.library_licence_text) shouldContain "Apache License"
    }

    @Test
    fun `links open source, website and licence`() {
        val controller = launch()
        val library = controller.get().libraries.first { it.hasSourceAndWebsite() }
        val dialog = controller.get().open(library)

        val opened =
            listOf(R.id.library_source, R.id.library_website, R.id.library_view_license).map { controller.follow(dialog, it) }

        opened shouldBe listOf(library.scm!!.url, library.website, library.licenses.minBy { it.name }.url)
        dialog.isShowing shouldBe true
    }

    @Test
    fun `detail hides the links a library has no address for`() {
        val activity = launch().get()
        val library = activity.libraries.first { it.scm?.url == null && it.website == null }

        val dialog = activity.open(library)

        listOf(R.id.library_source, R.id.library_website, R.id.library_sponsor, R.id.library_view_license)
            .filter { dialog.findViewById<Button>(it)!!.isVisible } shouldBe listOf(R.id.library_view_license)
    }

    @Test
    fun `two fast taps show one dialog`() {
        val activity = launch().get()
        val row = activity.rowAt(0)

        row.root.performClick()
        row.root.performClick()
        idle()

        ShadowDialog.getShownDialogs() shouldHaveSize 1
        activity.dialogFragments() shouldHaveSize 1
    }

    @Test
    fun `tap after the state is saved shows no dialog`() {
        val controller = launch()
        val row = controller.get().rowAt(0)
        controller.pause().stop().saveInstanceState(Bundle())

        row.root.performClick()
        idle()

        controller.get().dialogFragments().shouldBeEmpty()
    }

    @Test
    fun `OK closes the dialog`() {
        val activity = launch().get()
        val dialog = activity.open(activity.libraries.first())

        dialog.getButton(BUTTON_POSITIVE).performClick()
        idle()

        dialog.isShowing shouldBe false
    }

    @Test
    fun `dialog survives a recreation`() {
        val controller = launch()
        val library = controller.get().libraries.first()
        controller.get().open(library)

        controller.recreate()
        idle()

        latestDialog().isShowing shouldBe true
        latestDialog().title() shouldBe library.name
    }

    @Test
    fun `scroll position survives a recreation`() {
        val controller = launch()
        controller.get().layoutManager().scrollToPositionWithOffset(30, 0)
        idle()

        controller.recreate()
        idle()

        controller.get().layoutManager().findFirstVisibleItemPosition() shouldBe 30
    }

    @Test
    fun `a dialog for a library the list does not hold closes itself`() {
        val activity = launch().get()

        LibraryDetailFragment.showOnce(activity.supportFragmentManager, "org.example:removed")
        idle()

        activity.dialogFragments().shouldBeEmpty()
    }

    private fun launch(): ActivityController<LibsActivity> =
        Robolectric
            .buildActivity(LibsActivity::class.java)
            .setup()
            .also {
                controllers += it
                idle()
            }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    }

    private fun Activity.isNightMode() =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    private fun Activity.title() =
        findViewById<ToolbarLayout>(R.id.toolbar_layout)
            .toolbar.title
            .toString()

    private val LibsActivity.list: RecyclerView get() = findViewById(R.id.libraries)

    private val LibsActivity.rows: List<ItemLibraryBinding>
        get() = list.children.map { ItemLibraryBinding.bind(it) }.toList()

    private fun LibsActivity.layoutManager() = list.layoutManager as LinearLayoutManager

    private fun LibsActivity.rowAt(position: Int): ItemLibraryBinding {
        layoutManager().scrollToPositionWithOffset(position, 0)
        idle()
        return ItemLibraryBinding.bind(list.findViewHolderForAdapterPosition(position)!!.itemView)
    }

    private fun LibsActivity.open(library: Library): AlertDialog {
        rowAt(libraries.indexOf(library)).root.performClick()
        idle()
        return latestDialog()
    }

    private fun LibsActivity.dialogFragments() = supportFragmentManager.fragments.filterIsInstance<DialogFragment>()

    private fun latestDialog() = ShadowDialog.getLatestDialog() as AlertDialog

    private fun AlertDialog.title() = text(appcompatR.id.alertTitle)

    private fun AlertDialog.text(id: Int) = findViewById<TextView>(id)!!.text.toString()

    private fun LibsActivity.aboutLibrariesCore() = libraries.first { it.uniqueId == "com.mikepenz:aboutlibraries-core" }

    private fun Library.hasSourceAndWebsite() = scm?.url != null && website != null

    /** The address a tap on the link [id] opens. */
    private fun ActivityController<LibsActivity>.follow(
        dialog: AlertDialog,
        id: Int,
    ): String? {
        dialog.findViewById<Button>(id)!!.performClick()
        idle()
        val intent = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        intent.action shouldBe Intent.ACTION_VIEW
        return intent.dataString
    }
}
