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
package de.lemke.oneuisample

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class BackupRulesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `the backup rules leave out nothing`() {
        context.backupRules().shouldBeEmpty()
    }

    @Test
    fun `an include and an exclude are listed with their section`() {
        val fullBackupContent =
            """
            <full-backup-content>
                <include domain="sharedpref" path="."/>
                <exclude domain="sharedpref" path="device.xml"/>
            </full-backup-content>
            """
        val dataExtractionRules =
            """
            <data-extraction-rules>
                <cloud-backup>
                    <exclude domain="database" path="app"/>
                </cloud-backup>
                <device-transfer>
                    <exclude domain="file" path="secrets"/>
                </device-transfer>
            </data-extraction-rules>
            """

        rulesIn(parser(fullBackupContent), "full-backup-content").shouldContainExactly(
            "full-backup-content: include sharedpref .",
            "full-backup-content: exclude sharedpref device.xml",
        )
        rulesIn(parser(dataExtractionRules), "data-extraction-rules").shouldContainExactly(
            "cloud-backup: exclude database app",
            "device-transfer: exclude file secrets",
        )
    }

    @Test
    fun `a rule file in the place of the other fails`() {
        val error = shouldThrow<IllegalStateException> { rulesIn(parser("<data-extraction-rules/>"), "full-backup-content") }

        error.message shouldBe "The root tag is <data-extraction-rules>, not <full-backup-content>"
    }

    @Test
    fun `a manifest that turns the backup off fails`() {
        context.applicationInfo.flags = context.applicationInfo.flags and FLAG_ALLOW_BACKUP.inv()

        val error = shouldThrow<IllegalStateException> { context.backupRules() }

        error.message shouldBe "The manifest turns the backup off"
    }

    private fun parser(xml: String): XmlPullParser = Xml.newPullParser().apply { setInput(xml.trimIndent().reader()) }
}
