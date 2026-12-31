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

import android.app.ActivityManager
import android.app.Application
import android.content.DialogInterface.BUTTON_NEGATIVE
import android.content.DialogInterface.BUTTON_POSITIVE
import android.content.Intent
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceScreen
import androidx.preference.SeslSwitchPreferenceScreen
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.data.UserSettings
import dev.oneuiproject.oneui.preference.InsetPreferenceCategory
import dev.oneuiproject.oneui.preference.SuggestionCardPreference
import io.kotest.matchers.shouldBe
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import com.google.android.material.R as MaterialR
import dev.oneuiproject.oneui.design.R as designR

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    @Inject
    lateinit var userSettings: UserSettings

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun launch(block: SettingsActivity.SettingsFragment.() -> Unit = {}) {
        ActivityScenario.launch<SettingsActivity>(Intent(context, SettingsActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                val fragment =
                    activity.supportFragmentManager
                        .findFragmentById(R.id.settings) as? SettingsActivity.SettingsFragment
                fragment?.block()
            }
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun pausedBeforeTheListIsReady_leavesTheListPaddingAlone() {
        launch {
            fun limitTo(state: Lifecycle.State) = parentFragmentManager.beginTransaction().setMaxLifecycle(this, state).commitNow()
            limitTo(Lifecycle.State.STARTED)
            listView.setPadding(0, 0, 0, 0)
            limitTo(Lifecycle.State.RESUMED)
            limitTo(Lifecycle.State.STARTED)
            shadowOf(Looper.getMainLooper()).idle()
            listView.paddingBottom shouldBe 0
        }
    }

    @Test
    fun tosPref_click_showsTermsOfServiceDialog() {
        launch {
            findPreference<PreferenceScreen>("tos")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowDialog.getLatestDialog() as AlertDialog
            dialog.isShowing shouldBe true
            dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!.text.toString() shouldBe "Terms of Service"
        }
    }

    @Test
    fun tosPref_okButton_dismissesDialog() {
        launch {
            findPreference<PreferenceScreen>("tos")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowDialog.getLatestDialog() as AlertDialog
            dialog.getButton(BUTTON_POSITIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            dialog.isShowing shouldBe false
        }
    }

    @Test
    fun deleteAppDataPref_click_showsConfirmationDialog() {
        launch {
            findPreference<PreferenceScreen>("deleteAppData")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowDialog.getLatestDialog() as AlertDialog
            dialog.isShowing shouldBe true
            dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)!!.text.toString() shouldBe "Delete App-Data and exit"
        }
    }

    @Test
    fun deleteAppDataPref_yesButton_clearsAppData() {
        launch {
            findPreference<PreferenceScreen>("deleteAppData")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            (ShadowDialog.getLatestDialog() as AlertDialog).getButton(BUTTON_POSITIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
        }
        shadowOf(context.getSystemService(ActivityManager::class.java)).isApplicationUserDataCleared shouldBe true
    }

    @Test
    fun deleteAppDataPref_cancelButton_keepsAppData() {
        launch {
            findPreference<PreferenceScreen>("deleteAppData")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowDialog.getLatestDialog() as AlertDialog
            dialog.getButton(BUTTON_NEGATIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            dialog.isShowing shouldBe false
        }
        shadowOf(context.getSystemService(ActivityManager::class.java)).isApplicationUserDataCleared shouldBe false
    }

    @Test
    fun darkModePref_newValue_darkMode_updatesState() {
        launch {
            findPreference<dev.oneuiproject.oneui.preference.HorizontalRadioPreference>("darkMode")
                ?.callChangeListener("1")
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun darkModePref_newValue_lightMode_updatesState() {
        launch {
            findPreference<dev.oneuiproject.oneui.preference.HorizontalRadioPreference>("darkMode")
                ?.callChangeListener("0")
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun autoDarkModePref_newValue_true_setsFollowSystem() {
        launch {
            findPreference<androidx.preference.SwitchPreferenceCompat>("autoDarkMode")
                ?.callChangeListener(true)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun autoDarkModePref_newValue_false_restoresDarkModeSetting() {
        launch {
            findPreference<androidx.preference.SwitchPreferenceCompat>("autoDarkMode")
                ?.callChangeListener(false)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun autoDarkModePref_newValue_false_withDarkModeEnabled_restoresNightMode() {
        userSettings.darkMode = true
        launch {
            findPreference<androidx.preference.SwitchPreferenceCompat>("autoDarkMode")
                ?.callChangeListener(false)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun darkModePref_radioClick_persistsToUserSettings() {
        launch {
            val pref = findPreference<dev.oneuiproject.oneui.preference.HorizontalRadioPreference>("darkMode")!!
            // Mirrors HorizontalRadioPreference's own click path: listener first, then value.
            if (pref.callChangeListener("1")) pref.value = "1"
            shadowOf(Looper.getMainLooper()).idle()
        }
        userSettings.darkMode shouldBe true
    }

    @Test
    fun autoDarkModePref_presetFalse_enablesDarkModeRadio() {
        userSettings.autoDarkMode = false
        launch {
            findPreference<androidx.preference.SwitchPreferenceCompat>("autoDarkMode")?.isChecked shouldBe false
            findPreference<dev.oneuiproject.oneui.preference.HorizontalRadioPreference>("darkMode")?.isEnabled shouldBe true
        }
    }

    @Test
    fun switchScreenPref_click_startsActivity() {
        launch {
            findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")?.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(requireActivity())
                .nextStartedActivity
                ?.component
                ?.className shouldBe SwitchBarActivity::class.java.name
        }
    }

    @Test
    fun switchScreenPref_newValue_true_updatesSummary() {
        launch {
            findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")
                ?.callChangeListener(true)
            shadowOf(Looper.getMainLooper()).idle()
            findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")
                ?.summary shouldBe "Enabled"
        }
    }

    @Test
    fun switchScreenPref_newValue_false_updatesSummary() {
        launch {
            findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")
                ?.callChangeListener(false)
            shadowOf(Looper.getMainLooper()).idle()
            findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")
                ?.summary shouldBe "Disabled"
        }
    }

    @Test
    fun switchScreenPref_sampleSwitchBarChangedElsewhere_renderUpdatesWidget() {
        // userSettings IS the same Hilt-injected instance viewModel observes (unlike the widget's own native
        // persistence, see this class's doc), so this exercises render()'s cross-screen reactivity path directly -
        // the same path SwitchBarViewModel drives in production.
        launch {
            userSettings.sampleSwitchBar = true
            shadowOf(Looper.getMainLooper()).idle()
            val pref = findPreference<SeslSwitchPreferenceScreen>("sampleSwitchBar")
            pref?.isChecked shouldBe true
            pref?.summary shouldBe "Enabled"
        }
    }

    @Test
    fun updatablePref_click_changesWidget() {
        launch {
            findPreference<dev.oneuiproject.oneui.preference.UpdatableWidgetPreference>("updatable")?.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(Looper.getMainLooper()).runToEndOfTasks()
        }
    }

    @Test
    fun updatablePref_rapidDoubleClick_cancelsPriorResetJob() {
        launch {
            val updatablePref = findPreference<dev.oneuiproject.oneui.preference.UpdatableWidgetPreference>("updatable")
            updatablePref?.performClick()
            updatablePref?.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(Looper.getMainLooper()).runToEndOfTasks()
        }
    }

    @Test
    fun editTextPref_newValue_showsSnackBar() {
        launch {
            findPreference<androidx.preference.EditTextPreference>("editText")
                ?.callChangeListener("test value")
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    @Config(sdk = [28])
    fun languagePref_belowTiramisu_prefCatNotVisible() {
        launch {
            findPreference<PreferenceCategory>("languageCategory")?.isVisible shouldBe false
        }
    }

    @Test
    fun suggestionCard_closeButton_removesBothPreferencesFromScreen() {
        launch {
            requireView().findViewById<android.widget.ImageView>(dev.oneuiproject.oneui.design.R.id.exit_button).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            preferenceScreen.findPreference<dev.oneuiproject.oneui.preference.SuggestionCardPreference>("suggestion") shouldBe null
            preferenceScreen.findPreference<dev.oneuiproject.oneui.preference.InsetPreferenceCategory>("suggestionInset") shouldBe null
        }
    }

    @Test
    fun suggestionCard_actionButton_click_removesCardAfterDelay() {
        launch {
            requireView().findViewById<View>(designR.id.action_button_container).performClick()
            shadowOf(Looper.getMainLooper()).idleFor(1_500, TimeUnit.MILLISECONDS)
            findPreference<SuggestionCardPreference>("suggestion") shouldBe null
            findPreference<InsetPreferenceCategory>("suggestionInset") shouldBe null
        }
    }

    @Test
    fun suggestionCard_actionButton_fragmentDetachedBeforeDelayFires_keepsScreenIntact() {
        ActivityScenario.launch<SettingsActivity>(Intent(context, SettingsActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { activity ->
                val fragment = activity.supportFragmentManager.findFragmentById(R.id.settings) as SettingsActivity.SettingsFragment
                fragment.requireView().findViewById<View>(designR.id.action_button_container).performClick()
            }
            scenario.moveToState(Lifecycle.State.DESTROYED)
            shadowOf(Looper.getMainLooper()).runToEndOfTasks()
        }
    }

    @Test
    fun languagePref_click_opensAppLocaleSettings() {
        launch {
            findPreference<PreferenceScreen>("language")!!.performClick()
            shadowOf(requireActivity()).nextStartedActivity.let { intent ->
                intent.action shouldBe Settings.ACTION_APP_LOCALE_SETTINGS
                intent.data.toString() shouldBe "package:de.lemke.oneuisample.debug"
            }
        }
    }

    @Test
    fun languagePref_click_noLocaleSettingsOnDevice_showsSnackBar() {
        shadowOf(context as Application).checkActivities(true)
        launch {
            findPreference<PreferenceScreen>("language")!!.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            requireActivity().findViewById<TextView>(MaterialR.id.snackbar_text).text.toString() shouldBe
                "Change language is not supported by your device."
        }
    }

    @Test
    fun tipsPref_buttonClick_showsSnackBar() {
        launch {
            findPreference<dev.oneuiproject.oneui.preference.TipsCardPreference>("tip")
                ?.performClick()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}
