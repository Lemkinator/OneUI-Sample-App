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

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import kotlin.io.path.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.name
import kotlin.io.path.writeText

/** Runs [block] on a Konsist scope of [sources], file name to text; `base` is the project path of their folder. */
internal fun withSourceScope(
    sources: Map<String, String>,
    block: (scope: KoScope, base: String) -> Unit,
) {
    val dir = createTempDirectory(Path("build", "tmp").toAbsolutePath(), "sources")
    try {
        sources.forEach { (name, text) -> dir.resolve(name).writeText(text) }
        block(Konsist.scopeFromExternalDirectories(listOf(dir.toString())), "/app/build/tmp/${dir.name}")
    } finally {
        dir.toFile().deleteRecursively()
    }
}
