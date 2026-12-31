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
import android.content.Intent
import android.content.res.Configuration
import android.os.Looper
import android.text.style.ClickableSpan
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import java.io.File
import java.time.Duration
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OOBEActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    private fun launch(block: OOBEActivity.() -> Unit = {}) {
        ActivityScenario.launch<OOBEActivity>(Intent(context, OOBEActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { it.block() }
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun tosSpan_onClick_showsDialog() {
        launch {
            val tosTextView = findViewById<TextView>(R.id.oobe_intro_footer_tos_text)!!
            val spanned = tosTextView.text as android.text.Spanned
            val spans = spanned.getSpans(0, spanned.length, ClickableSpan::class.java)
            spans.size shouldBe 1
            spans[0].onClick(tosTextView)
            shadowOf(Looper.getMainLooper()).idle()
        }
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.isShowing shouldBe true
        dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!.text.toString() shouldBe "Terms of Service"
    }

    @Test
    fun header_showsTheAppNameAsHeading() {
        launch {
            val title = findViewById<TextView>(R.id.oobeTitle)
            title.text.toString() shouldBe "OneUI Sample App (Debug)"
            ViewCompat.isAccessibilityHeading(title) shouldBe true
        }
    }

    @Test
    fun systemBarInsets_becomePagePadding() {
        launch { paddingAfterInsets() shouldBe listOf(11, 22, 33, 44) }
    }

    @Test
    fun systemBarInsets_withFitsSystemWindowsDecor_addNoPadding() {
        val controller = Robolectric.buildActivity(OOBEActivity::class.java)
        val activity = controller.get()
        activity.window.decorView.fitsSystemWindows = true
        controller.setup()
        shadowOf(Looper.getMainLooper()).idle()
        activity.paddingAfterInsets() shouldBe listOf(0, 0, 0, 0)
        controller.pause().stop().destroy()
    }

    private fun OOBEActivity.paddingAfterInsets(): List<Int> {
        val page = findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(11, 22, 33, 44)).build()
        ViewCompat.dispatchApplyWindowInsets(page, insets)
        return listOf(page.paddingLeft, page.paddingTop, page.paddingRight, page.paddingBottom)
    }

    @Test
    fun onCreate_inflatesThreeTips() {
        launch {
            findViewById<ViewGroup>(R.id.oobe_intro_tips_container).childCount shouldBe 3
        }
    }

    @Test
    @Config(qualifiers = "w320dp")
    fun initFooterButton_narrowScreen_setsMatchParent() {
        launch {
            window.decorView
                .findViewById<View>(R.id.oobe_intro_footer_button)!!
                .layoutParams.width shouldBe ViewGroup.LayoutParams.MATCH_PARENT
        }
    }

    @Test
    @Config(qualifiers = "w400dp")
    fun initFooterButton_wideScreen_leavesWrapContent() {
        launch {
            window.decorView
                .findViewById<View>(R.id.oobe_intro_footer_button)!!
                .layoutParams.width shouldNotBe ViewGroup.LayoutParams.MATCH_PARENT
        }
    }

    @Test
    fun tosText_everyLocale_containsTheTermsLinkText() {
        val locales = localesWithOwnResources()
        locales.shouldContain(Locale.GERMAN)
        locales.forEach { locale ->
            val localized = context.createConfigurationContext(Configuration().apply { setLocale(locale) })
            val tos = localized.getString(R.string.tos)
            localized.getString(R.string.oobe_tos_text, tos) shouldContain tos
        }
    }

    private fun localesWithOwnResources(): List<Locale> =
        listOf(Locale.ENGLISH) +
            File("src/main/res")
                .listFiles()
                .orEmpty()
                .filter { it.name.startsWith("values-") && File(it, "strings.xml").declaresTosText() }
                .map { it.name.removePrefix("values-").toLanguageTag() }
                .map { Locale.forLanguageTag(it) }

    private fun File.declaresTosText(): Boolean = isFile && readText().contains("name=\"oobe_tos_text\"")

    private fun String.toLanguageTag(): String = if (startsWith("b+")) removePrefix("b+").replace('+', '-') else replace("-r", "-")

    @Test
    fun buildTosSpannable_wrapsLastOccurrence_inClickableSpan() {
        val tos = context.getString(R.string.tos)
        val tosText = context.getString(R.string.oobe_tos_text, tos)
        val spanned = buildTosSpannable(tosText, tos) {}
        val spans = spanned.getSpans(0, spanned.length, ClickableSpan::class.java)
        spans.size shouldBe 1
        val expectedStart = tosText.lastIndexOf(tos)
        spanned.getSpanStart(spans[0]) shouldBe expectedStart
        spanned.getSpanEnd(spans[0]) shouldBe expectedStart + tos.length
    }

    @Test
    fun footerButton_click_triggersAcceptTos() {
        ActivityScenario.launch<OOBEActivity>(Intent(context, OOBEActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                activity.window.decorView
                    .findViewById<View>(R.id.oobe_intro_footer_button)
                    ?.performClick()
            }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                activity.window.decorView
                    .findViewById<View>(R.id.oobe_intro_footer_button_progress)
                    ?.visibility shouldBe View.VISIBLE
                activity.window.decorView
                    .findViewById<View>(R.id.oobe_intro_footer_button)
                    ?.visibility shouldBe View.GONE
            }
        }
    }

    @Test
    fun footerButton_click_opensMainActivityAfter500ms_andFinishes() {
        ActivityScenario.launch<OOBEActivity>(Intent(context, OOBEActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            lateinit var activity: OOBEActivity
            scenario.onActivity {
                activity = it
                it.findViewById<View>(R.id.oobe_intro_footer_button)!!.performClick()
            }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(499))
            shadowOf(activity as Activity).nextStartedActivity shouldBe null
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1))
            shadowOf(activity as Activity).nextStartedActivity?.component?.className shouldBe MainActivity::class.java.name
            activity.isFinishing shouldBe true
            activity.findViewById<View>(R.id.oobe_intro_footer_button_progress)!!.visibility shouldBe View.VISIBLE
            activity.findViewById<View>(R.id.oobe_intro_footer_button)!!.visibility shouldBe View.GONE
        }
    }

    @Test
    fun acceptedTos_opensMainActivityOnlyOnceResumed_andOnceAcrossRecreation() {
        ActivityScenario.launch<OOBEActivity>(Intent(context, OOBEActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.moveToState(Lifecycle.State.STARTED)
            scenario.onActivity { it.findViewById<View>(R.id.oobe_intro_footer_button)!!.performClick() }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            shadowOf(context).nextStartedActivity shouldBe null
            scenario.onActivity { it.findViewById<View>(R.id.oobe_intro_footer_button_progress)!!.visibility shouldBe View.VISIBLE }

            scenario.recreate()
            scenario.moveToState(Lifecycle.State.RESUMED)
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(context).nextStartedActivity.component!!.className shouldBe MainActivity::class.java.name
            shadowOf(context).nextStartedActivity shouldBe null

            scenario.recreate()
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(context).nextStartedActivity shouldBe null
        }
    }
}
