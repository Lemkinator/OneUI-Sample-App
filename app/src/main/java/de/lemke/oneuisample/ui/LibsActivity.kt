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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.SeslScrollable
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withJson
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.ActivityLibsBinding
import de.lemke.oneuisample.databinding.ItemLibraryBinding
import de.lemke.oneuisample.ui.fragments.LibraryDetailFragment
import de.lemke.oneuisample.ui.util.author
import de.lemke.oneuisample.ui.util.licenceSummary
import dev.oneuiproject.oneui.app.AbsFloatingScrollActivity
import dev.oneuiproject.oneui.layout.ToolbarLayout
import dev.oneuiproject.oneui.recyclerview.ktx.enableCoreSeslFeatures
import dev.oneuiproject.oneui.utils.ItemDecorRule.ALL
import dev.oneuiproject.oneui.utils.ItemDecorRule.NONE
import dev.oneuiproject.oneui.utils.SemItemDecoration

class LibsActivity : AbsFloatingScrollActivity() {
    private lateinit var binding: ActivityLibsBinding
    internal val libraries: List<Library> by lazy {
        Libs
            .Builder()
            .withJson(this, R.raw.aboutlibraries)
            .build()
            .libraries
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLibsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.libraries.apply {
            layoutManager = LinearLayoutManager(context)
            adapter =
                LibraryAdapter(this@LibsActivity.libraries) { LibraryDetailFragment.showOnce(supportFragmentManager, it.uniqueId) }
            addItemDecoration(SemItemDecoration(context, ALL, NONE))
            enableCoreSeslFeatures()
        }
    }

    override fun getLayout(): ToolbarLayout = binding.root

    override fun getScrollingView(): SeslScrollable = binding.libraries

    override fun autoApplyBottomPadding(): Boolean = true
}

private class LibraryAdapter(
    private val libraries: List<Library>,
    private val onLibrary: (Library) -> Unit,
) : RecyclerView.Adapter<LibraryAdapter.Row>() {
    override fun getItemCount(): Int = libraries.size

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): Row = Row(ItemLibraryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(
        holder: Row,
        position: Int,
    ) {
        val library = libraries[position]
        holder.binding.apply {
            libraryName.text = library.name
            libraryAuthor.text = library.author
            libraryAuthor.isVisible = library.author.isNotBlank()
            libraryDescription.text = library.description
            libraryDescription.isVisible = libraryDescription.text.isNotBlank()
            librarySummary.text = library.licenceSummary
            librarySummary.isVisible = library.licenceSummary.isNotBlank()
            root.setOnClickListener { onLibrary(library) }
        }
    }

    class Row(
        val binding: ItemLibraryBinding,
    ) : RecyclerView.ViewHolder(binding.root)
}
