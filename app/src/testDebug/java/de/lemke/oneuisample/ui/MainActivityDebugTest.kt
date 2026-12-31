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
import android.os.Looper
import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.lemke.oneuisample.HiltTestRule
import de.lemke.oneuisample.R
import de.lemke.oneuisample.bypassOobe
import de.lemke.oneuisample.data.UserSettings
import io.kotest.matchers.shouldBe
import javax.inject.Inject
import leakcanary.AppWatcher
import leakcanary.LeakCanary
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CLICK_INTERVAL_MS = 600L

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityDebugTest {
    @get:Rule(order = 0)
    val hiltRule = HiltTestRule(this)

    @Inject
    lateinit var userSettings: UserSettings

    @Before
    fun setup() {
        hiltRule.inject()
        userSettings.bypassOobe()
    }

    private fun launch(block: (MainActivity) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            shadowOf(Looper.getMainLooper()).idle()
            // Robolectric's elapsedRealtime() starts below the 600 ms click interval.
            SystemClock.sleep(CLICK_INTERVAL_MS + 1)
            scenario.onActivity(block)
        }
    }

    @Test
    fun moreEndsWithLeaksItem() =
        launch { activity ->
            activity.touchMore().titles.last() shouldBe "Memory leaks"
        }

    @Test
    @Config(qualifiers = "sw600dp-w600dp-h1024dp")
    fun drawerShowsLeaksItem() =
        launch { activity ->
            activity.drawerItem(R.id.leaks_dest).isVisible shouldBe true
        }

    @Test
    fun leaksItemOpensLeakCanary() {
        // Robolectric skips LeakCanary's auto-install ContentProvider under HiltTestApplication.
        if (!AppWatcher.isInstalled) AppWatcher.manualInstall(ApplicationProvider.getApplicationContext())
        launch { activity ->
            activity.tapEntry(R.id.leaks_dest)
            shadowOf(activity as Activity).nextStartedActivity?.component shouldBe LeakCanary.newLeakDisplayActivityIntent().component
        }
    }
}
