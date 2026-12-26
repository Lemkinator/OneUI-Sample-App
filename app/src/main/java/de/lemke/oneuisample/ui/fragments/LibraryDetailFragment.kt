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
package de.lemke.oneuisample.ui.fragments

import android.app.Dialog
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.DialogLibraryBinding
import de.lemke.oneuisample.ui.LibsActivity
import de.lemke.oneuisample.ui.util.licenceAddress
import de.lemke.oneuisample.ui.util.licenceText
import de.lemke.oneuisample.ui.util.openURL
import de.lemke.oneuisample.ui.util.sponsorAddress

private const val TAG = "library"
private const val ARG_UNIQUE_ID = "uniqueId"

/** The description, links and licence texts of one library of [LibsActivity]. */
class LibraryDetailFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val uniqueId = requireArguments().getString(ARG_UNIQUE_ID)
        val library = (requireActivity() as LibsActivity).libraries.firstOrNull { it.uniqueId == uniqueId }
        val builder = AlertDialog.Builder(requireContext())
        if (library == null) {
            dismiss()
            return builder.create()
        }
        val binding = DialogLibraryBinding.inflate(layoutInflater)
        binding.libraryDescription.text = library.description
        binding.libraryDescription.isVisible = binding.libraryDescription.text.isNotBlank()
        binding.librarySource.bindLink(library.scm?.url)
        binding.libraryWebsite.bindLink(library.website)
        binding.librarySponsor.bindLink(library.sponsorAddress)
        binding.libraryViewLicense.bindLink(library.licenceAddress)
        binding.libraryLicenceText.text = library.licenceText
        binding.libraryLicenceText.isVisible = library.licenceText.isNotBlank()
        return builder
            .setTitle(library.name)
            .setView(binding.root)
            .setPositiveButton(R.string.ok, null)
            .create()
    }

    private fun Button.bindLink(address: String?) {
        isVisible = address != null
        setOnClickListener { context.openURL(address) }
    }

    companion object {
        /** Shows the dialog of the library [uniqueId], unless one already shows or the state is saved. */
        fun showOnce(
            fragmentManager: FragmentManager,
            uniqueId: String,
        ) {
            if (fragmentManager.isStateSaved || fragmentManager.findFragmentByTag(TAG) != null) return
            val fragment = LibraryDetailFragment()
            fragment.arguments = Bundle().apply { putString(ARG_UNIQUE_ID, uniqueId) }
            fragment.showNow(fragmentManager, TAG)
        }
    }
}
