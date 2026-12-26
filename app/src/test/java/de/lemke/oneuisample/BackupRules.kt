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

import android.content.Context
import android.content.pm.ApplicationInfo
import org.xmlpull.v1.XmlPullParser

private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

/**
 * Every `include` and `exclude` of the two backup rule files that the merged manifest names, as
 * `section: tag domain path`. Fails if the manifest turns the backup off or names no file, or a file stands in the place
 * of the other. Attributes such as `disableIfNoEncryptionCapabilities` are not reported.
 */
internal fun Context.backupRules(): List<String> {
    check(applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0) { "The manifest turns the backup off" }
    return assets.openXmlResourceParser("AndroidManifest.xml").use { manifest ->
        while (manifest.name != "application") manifest.next()
        rulesInFile(manifest.getAttributeResourceValue(ANDROID_NAMESPACE, "fullBackupContent", 0), "full-backup-content") +
            rulesInFile(manifest.getAttributeResourceValue(ANDROID_NAMESPACE, "dataExtractionRules", 0), "data-extraction-rules")
    }
}

private fun Context.rulesInFile(
    file: Int,
    root: String,
): List<String> {
    check(file != 0) { "The manifest names no <$root> file" }
    return resources.getXml(file).use { rulesIn(it, root) }
}

/** The rules of one file, whose root tag must be [root]. */
internal fun rulesIn(
    parser: XmlPullParser,
    root: String,
): List<String> {
    var section = root
    return buildList {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            val tag = parser.name
            when {
                parser.depth == 1 -> {
                    check(tag == root) { "The root tag is <$tag>, not <$root>" }
                }

                tag == "include" || tag == "exclude" -> {
                    add("$section: $tag ${parser.getAttributeValue(null, "domain")} ${parser.getAttributeValue(null, "path")}")
                }

                else -> {
                    section = tag
                }
            }
        }
    }
}
