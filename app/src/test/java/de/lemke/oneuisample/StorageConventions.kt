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

import com.lemonappdev.konsist.api.container.KoScope

private const val CALLS =
    "getSharedPreferences|getPreferences|getDefaultSharedPreferences|databaseBuilder|openOrCreateDatabase|SQLiteOpenHelper|" +
        "KSafe|preferencesDataStore|preferencesDataStoreFile|dataStoreFile|openFileOutput|getDir|" +
        "getDatabasePath|getFileStreamPath|getExternalFilesDir|createDeviceProtectedStorageContext"
private const val FOLDERS = "[Ff]ilesDir|[Cc]acheDir|[Cc]odeCacheDir|[Nn]oBackupFilesDir|[Dd]ataDir|[Ee]xternalCacheDir"

/** A call with its brackets (group 1), or a folder by its property or getter name (group 2). */
private val storageCall = Regex("""\b(?:($CALLS)\s*(?:<[^()]*>)?\s*\(|(?:get(?=[A-Z])|(?=[a-z]))($FOLDERS)\b)""")

private data class StorageCall(
    val file: String,
    val location: String,
    val name: String,
)

/**
 * Fails unless the files of this scope hold exactly the storage calls in [known], file name to call names, so that
 * someone decides about the backup of every new store. A getter counts under its property name.
 *
 * Names match without type resolution, outside comments and imports. A second file written at a listed call goes unnoticed.
 * Files with the same name share an entry.
 */
internal fun KoScope.assertStorageCalls(known: Map<String, Set<String>>) {
    val found =
        files.sortedBy { portableProjectPath(it.projectPath) }.flatMap { file ->
            SourceComments
                .withoutComments(file.text)
                .lines()
                .withIndex()
                .filterNot { (_, line) -> line.trimStart().startsWith("import ") }
                .flatMap { (index, line) ->
                    storageCall.findAll(line).map { match ->
                        val (call, folder) = match.destructured
                        val name = call.ifEmpty { folder.replaceFirstChar(Char::lowercaseChar) }
                        StorageCall(file.nameWithExtension, "${portableProjectPath(file.projectPath)}:${index + 1}", name)
                    }
                }
        }
    val unlisted = found.filterNot { it.name in known[it.file].orEmpty() }.map { "${it.location}: ${it.name}" }
    val gone =
        known.flatMap { (file, names) ->
            names.filter { name -> found.none { it.file == file && it.name == name } }.map { "$file: $it is listed but gone" }
        }
    val differences = unlisted + gone
    if (differences.isNotEmpty()) {
        throw AssertionError(
            differences.joinToString(
                "\n",
                prefix = "The storage calls differ from the known list:\n",
                postfix = "\nDecide whether Android's backup may take the new file, then list the call.",
            ),
        )
    }
}
