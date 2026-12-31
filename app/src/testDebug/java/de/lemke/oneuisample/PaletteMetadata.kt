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

import org.xmlpull.v1.XmlPullParser

/**
 * The colors that an app hands to the color palette of One UI, read from its `meta_<app>.xml`.
 *
 * @property targetPackage the package whose colors the palette replaces.
 */
internal data class PaletteMetadata(
    val targetPackage: String,
    val entries: List<PaletteEntry>,
)

/**
 * One color resource of a [PaletteMetadata].
 *
 * @property uid the name of the entry, unique within the file.
 * @property colorName the name of the color resource that the palette replaces.
 * @property valueRef the palette color that replaces it.
 */
internal data class PaletteEntry(
    val uid: String,
    val colorName: String,
    val valueRef: String,
)

/**
 * Reads the palette file from this parser, for example from `resources.getXml(R.xml.meta_<app>)` or, for the file of another
 * build type, from its source. Throws [IllegalStateException] on an entry without one of its attributes.
 */
internal fun XmlPullParser.readPaletteMetadata(): PaletteMetadata {
    var targetPackage = ""
    val entries = mutableListOf<PaletteEntry>()
    while (next() != XmlPullParser.END_DOCUMENT) {
        if (eventType != XmlPullParser.START_TAG) continue
        when (name) {
            "AppMetaData" -> targetPackage = attribute("TargetPackageName")
            "Property" -> entries += PaletteEntry(attribute("UID"), attribute("DestAttribName"), attribute("ValueRef"))
        }
    }
    return PaletteMetadata(targetPackage, entries)
}

private fun XmlPullParser.attribute(name: String) = checkNotNull(getAttributeValue(null, name)) { "$name is missing" }
