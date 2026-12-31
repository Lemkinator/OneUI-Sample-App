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

import android.os.Bundle
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import androidx.appcompat.widget.SeslProgressBar
import androidx.core.view.updateLayoutParams
import androidx.core.widget.SeslScrollable
import androidx.lifecycle.Lifecycle.State.RESUMED
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.FragmentTabDesignSubtabProgressBarBinding
import de.lemke.oneuisample.ui.util.autoCleared
import de.lemke.oneuisample.ui.util.launchAndRepeatWithViewLifecycle
import dev.oneuiproject.oneui.app.AbsFloatingScrollFragment
import dev.oneuiproject.oneui.delegates.FloatingScrollDelegate.ToolbarLayoutHost
import dev.oneuiproject.oneui.dialog.ProgressDialog
import dev.oneuiproject.oneui.dialog.ProgressDialog.ProgressStyle
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SubtabProgressBarFragment : AbsFloatingScrollFragment(R.layout.fragment_tab_design_subtab_progress_bar) {
    private val binding by autoCleared { FragmentTabDesignSubtabProgressBarBinding.bind(requireView()) }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        listOf(binding.progressbar1, binding.progressbar2, binding.progressbar3, binding.progressbar4)
            .forEach {
                it.setMode(SeslProgressBar.MODE_CIRCLE)
                it.progress = 0
                it.max = PROGRESS_MAX
            }
        binding.progressbar5.progress = 0
        binding.progressbar5.max = PROGRESS_MAX
        startProgressUpdater()
        binding.buttonShowProgressDialog.setOnClickListener { showProgressDialogDemo() }
    }

    override fun getScrollingView(): SeslScrollable = binding.progressScrollView

    override fun autoApplyBottomPadding(): Boolean = true

    override fun onBottomOcclusionChanged(
        bottomOcclusion: Int,
        navBarInset: Int,
        ablCurrentHeight: Int,
    ) {
        // The page is as high as the window but starts below the app bar. The action bar itself only makes up for the expanded part.
        val collapsedHeight = (requireActivity() as ToolbarLayoutHost).getLayout().appBarLayout.seslGetCollapsedHeight()
        val gap = resources.getDimensionPixelSize(R.dimen.floating_margin)
        binding.floatingActionBar.updateLayoutParams<MarginLayoutParams> {
            bottomMargin = bottomOcclusion + collapsedHeight.toInt() + gap
        }
    }

    private fun startProgressUpdater() {
        launchAndRepeatWithViewLifecycle(RESUMED) {
            while (true) {
                listOf(binding.progressbar1, binding.progressbar2, binding.progressbar3, binding.progressbar4, binding.progressbar5)
                    .forEach { bar -> bar.progress = (bar.progress + 1) % PROGRESS_MAX }
                delay(16.milliseconds)
            }
        }
    }

    private fun showProgressDialogDemo() {
        val dialog =
            ProgressDialog(requireContext()).apply {
                setMessage(getString(R.string.loading))
                setProgressStyle(ProgressStyle.HORIZONTAL)
                show()
            }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                for (p in 0..PROGRESS_DIALOG_MAX) {
                    dialog.progress = p
                    delay(PROGRESS_DIALOG_STEP_DELAY_MS)
                }
            } finally {
                // Window may already be gone if the host activity is finishing/destroyed.
                runCatching { dialog.dismiss() }
            }
        }
    }

    companion object {
        private const val PROGRESS_MAX = 1_000
        private const val PROGRESS_DIALOG_MAX = 100
        private val PROGRESS_DIALOG_STEP_DELAY_MS = 25.milliseconds
    }
}
