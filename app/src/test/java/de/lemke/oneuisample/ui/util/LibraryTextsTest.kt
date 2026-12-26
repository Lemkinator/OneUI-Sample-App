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

import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Funding
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.entity.Organization
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

private val bare =
    Library(
        uniqueId = "org.example:library",
        artifactVersion = null,
        name = "Library",
        description = null,
        website = null,
        developers = emptyList(),
        organization = null,
        scm = null,
        licenses = emptySet(),
    )

private fun developer(name: String?) = Developer(name = name, organisationUrl = null)

private fun licence(
    name: String,
    url: String? = null,
    content: String? = null,
) = License(name = name, url = url, licenseContent = content, hash = name)

private val organization = Organization(name = "Org", url = null)

class LibraryTextsTest :
    ShouldSpec(
        {
            context("author") {
                should("join the developer names") {
                    bare.copy(developers = listOf(developer("Ada"), developer(null), developer("Grace"))).author shouldBe "Ada, Grace"
                }
                should("name the organization of a library without developers") {
                    bare.copy(organization = organization).author shouldBe "Org"
                }
                should("be empty without developers and organization") {
                    bare.author shouldBe ""
                }
                should("be empty for a developer without a name, organization or not") {
                    bare.copy(developers = listOf(developer(null)), organization = organization).author shouldBe ""
                }
            }
            context("licenceSummary") {
                should("be empty without version and licence") {
                    bare.licenceSummary shouldBe ""
                }
                should("put the version before the licences by name") {
                    bare.copy(artifactVersion = "1.5.0", licenses = setOf(licence("MIT"), licence("Apache"))).licenceSummary shouldBe
                        "1.5.0 · Apache · MIT"
                }
                should("leave a blank version out") {
                    bare.copy(artifactVersion = " ", licenses = setOf(licence("MIT"))).licenceSummary shouldBe "MIT"
                }
            }
            context("licenceText") {
                should("be empty without a licence") {
                    bare.licenceText shouldBe ""
                }
                should("show the name and page of a licence without a text") {
                    val licences =
                        setOf(
                            licence("C"),
                            licence("A", content = "MIT text"),
                            licence("B", url = "https://example.org/licence", content = " "),
                        )

                    bare.copy(licenses = licences).licenceText shouldBe
                        """
                        MIT text

                        B
                        https://example.org/licence

                        C
                        """.trimIndent()
                }
            }
            context("sponsorAddress") {
                should("be the address of the first funding entry") {
                    val funding =
                        setOf(
                            Funding(platform = "GITHUB", url = "https://example.org/first"),
                            Funding(platform = "PATREON", url = "https://example.org/second"),
                        )

                    bare.copy(funding = funding).sponsorAddress shouldBe "https://example.org/first"
                }
                should("be null without a funding entry") {
                    bare.sponsorAddress.shouldBeNull()
                }
            }
            context("licenceAddress") {
                should("be the address of the first licence by name") {
                    val licences =
                        setOf(licence("MIT", url = "https://example.org/mit"), licence("Apache", url = "https://example.org/apache"))

                    bare.copy(licenses = licences).licenceAddress shouldBe "https://example.org/apache"
                }
                should("be null without a licence") {
                    bare.licenceAddress.shouldBeNull()
                }
            }
        },
    )
