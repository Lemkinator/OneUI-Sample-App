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
import androidx.core.widget.SeslScrollable
import dagger.hilt.android.AndroidEntryPoint
import de.lemke.oneuisample.databinding.ActivitySeekBarBinding
import dev.oneuiproject.oneui.app.AbsFloatingScrollActivity
import dev.oneuiproject.oneui.ktx.updateDualColorRange
import dev.oneuiproject.oneui.layout.ToolbarLayout

@AndroidEntryPoint
class SeekBarActivity : AbsFloatingScrollActivity() {
    private lateinit var binding: ActivitySeekBarBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySeekBarBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.seekbarOverlap.updateDualColorRange(DUAL_COLOR_RANGE)
        binding.seekbarLevelSeamless.setSeamless(true)
    }

    override fun getLayout(): ToolbarLayout = binding.root

    override fun getScrollingView(): SeslScrollable = binding.seekBarScrollView

    override fun autoApplyBottomPadding(): Boolean = true

    companion object {
        private const val DUAL_COLOR_RANGE = 70
    }
}
