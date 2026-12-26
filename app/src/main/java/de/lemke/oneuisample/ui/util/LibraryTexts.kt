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
package de.lemke.oneuisample.ui.util

import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License

/** The developer names of this library, or without developers the name of its organization. */
internal val Library.author: String
    get() =
        if (developers.isEmpty()) {
            organization?.name.orEmpty()
        } else {
            developers.mapNotNull { it.name }.joinToString(", ")
        }

/** The licences of this library by name, since their set has no order of its own. */
private val Library.sortedLicences: List<License>
    get() = licenses.sortedBy { it.name }

/** The version and the licence names of this library. */
internal val Library.licenceSummary: String
    get() = (listOfNotNull(artifactVersion?.takeIf(String::isNotBlank)) + sortedLicences.map { it.name }).joinToString(" · ")

/** The text of each licence of this library; a licence without a text shows its name and page. */
internal val Library.licenceText: String
    get() =
        sortedLicences.joinToString("\n\n") { licence ->
            licence.licenseContent?.takeIf(String::isNotBlank) ?: listOfNotNull(licence.name, licence.url).joinToString("\n")
        }

internal val Library.sponsorAddress: String?
    get() = funding.firstOrNull()?.url

internal val Library.licenceAddress: String?
    get() = sortedLicences.firstOrNull()?.url
