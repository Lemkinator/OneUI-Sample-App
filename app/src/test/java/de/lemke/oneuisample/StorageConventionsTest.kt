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

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

private const val DECIDE = "Decide whether Android's backup may take the new file, then list the call."

class StorageConventionsTest : ShouldSpec(
    {
        val cacheFile =
            """
            package demo

            fun file(context: Context) = File(context.cacheDir, "a")
            """.trimIndent()

        should("pass on a listed call") {
            withSourceScope(mapOf("Probe.kt" to cacheFile)) { scope, _ ->
                shouldNotThrowAny { scope.assertStorageCalls(mapOf("Probe.kt" to setOf("cacheDir"))) }
            }
        }
        should("fail on a call in a file that is not listed") {
            val database =
                """
                package demo

                fun database(context: Context) = Room.databaseBuilder<AppDatabase>(context, "app")

                fun store(context: Context) = context.dataStoreFile(context.filesDir.name)
                """.trimIndent()

            withSourceScope(mapOf("Cache.kt" to cacheFile, "Database.kt" to database)) { scope, base ->
                val error = shouldThrow<AssertionError> { scope.assertStorageCalls(mapOf("Cache.kt" to setOf("cacheDir"))) }

                error.message shouldBe
                    "The storage calls differ from the known list:\n" +
                    "$base/Database.kt:3: databaseBuilder\n" +
                    "$base/Database.kt:5: dataStoreFile\n" +
                    "$base/Database.kt:5: filesDir\n" +
                    DECIDE
            }
        }
        should("fail on a listed call that is gone") {
            val known = mapOf("Probe.kt" to setOf("cacheDir", "getDir"), "Gone.kt" to setOf("KSafe"))

            withSourceScope(mapOf("Probe.kt" to cacheFile)) { scope, _ ->
                val error = shouldThrow<AssertionError> { scope.assertStorageCalls(known) }

                error.message shouldBe
                    "The storage calls differ from the known list:\n" +
                    "Probe.kt: getDir is listed but gone\n" +
                    "Gone.kt: KSafe is listed but gone\n" +
                    DECIDE
            }
        }
        should("ignore comments and imports") {
            val source =
                """
                package demo

                import android.content.Context.getCacheDir

                // context.filesDir
                /* getSharedPreferences("a", 0) */
                class Probe(private val secrets: KSafe)
                """.trimIndent()

            withSourceScope(mapOf("Probe.kt" to source)) { scope, _ -> shouldNotThrowAny { scope.assertStorageCalls(emptyMap()) } }
        }
        should("find a getter reference") {
            val source =
                """
                package demo

                val folder = Context::getNoBackupFilesDir
                """.trimIndent()

            withSourceScope(mapOf("Probe.kt" to source)) { scope, _ ->
                shouldNotThrowAny { scope.assertStorageCalls(mapOf("Probe.kt" to setOf("noBackupFilesDir"))) }
            }
        }
    },
)
