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
import android.os.Looper
import androidx.appcompat.widget.SeslSwitchBar
import androidx.appcompat.widget.SwitchCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.data.UserSettings
import io.kotest.matchers.shouldBe
import javax.inject.Inject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SwitchBarActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    @Inject
    lateinit var userSettings: UserSettings

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    private fun launch(block: SwitchBarActivity.() -> Unit = {}) {
        ActivityScenario.launch<SwitchBarActivity>(Intent(context, SwitchBarActivity::class.java)).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { it.block() }
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(Looper.getMainLooper()).runToEndOfTasks()
        }
    }

    @Test
    fun onSwitchChanged_true_updatesViewModel() {
        userSettings.sampleSwitchBar = false
        launch {
            onSwitchChanged(SwitchCompat(this), true)
        }
        userSettings.sampleSwitchBar shouldBe true
    }

    @Test
    fun onSwitchChanged_false_updatesViewModel() {
        userSettings.sampleSwitchBar = true
        launch {
            onSwitchChanged(SwitchCompat(this), false)
        }
        userSettings.sampleSwitchBar shouldBe false
    }

    @Test
    fun switchBar_showsTheStoredValueAndStoresATap() {
        userSettings.sampleSwitchBar = true
        launch {
            val switchBar = findViewById<SeslSwitchBar>(R.id.switchBar)
            switchBar.isChecked shouldBe true
            switchBar.isChecked = false
        }
        userSettings.sampleSwitchBar shouldBe false
    }
}
