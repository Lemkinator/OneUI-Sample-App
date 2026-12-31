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

import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout.LayoutParams
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat.Type.displayCutout
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle.State.RESUMED
import dagger.hilt.android.AndroidEntryPoint
import de.lemke.oneuisample.R
import de.lemke.oneuisample.databinding.ActivityOobeBinding
import de.lemke.oneuisample.ui.util.collectState
import de.lemke.oneuisample.ui.util.toSquircleBitmap
import dev.oneuiproject.oneui.widget.OnboardingTipsItemView

@AndroidEntryPoint
class OOBEActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOobeBinding
    private val viewModel: OOBEViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOobeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        initHeader()
        initTipsItems()
        initToSView()
        initFooterButton()
        collectState(viewModel.tosAcceptance) { renderTosAcceptance(it) }
        collectState(viewModel.tosAcceptance, minActiveState = RESUMED) { if (it == TosAcceptance.Accepted) onTosAccepted() }
    }

    private fun applyInsets() {
        if (window.decorView.fitsSystemWindows) return
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, windowInsets ->
            val insets = windowInsets.getInsets(systemBars() or displayCutout())
            root.updatePadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }

    private fun initHeader() {
        val iconSize = resources.getDimensionPixelSize(R.dimen.oobe_icon_size)
        binding.oobeIcon.setImageBitmap(applicationInfo.loadIcon(packageManager).toSquircleBitmap(iconSize))
        ViewCompat.setAccessibilityHeading(binding.oobeTitle, true)
    }

    private fun renderTosAcceptance(tosAcceptance: TosAcceptance) {
        val isIdle =
            when (tosAcceptance) {
                TosAcceptance.Idle -> true
                TosAcceptance.Accepting, TosAcceptance.Accepted, TosAcceptance.Navigated -> false
            }
        binding.oobeIntroFooterTosText.isEnabled = isIdle
        binding.oobeIntroFooterButton.isVisible = isIdle
        binding.oobeIntroFooterButtonProgress.isVisible = !isIdle
    }

    private fun onTosAccepted() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
        viewModel.onTosAcceptedHandled()
    }

    private fun initTipsItems() {
        val tipsData =
            listOf(
                Triple(R.string.oobe_onboard_msg1_title, R.string.oobe_onboard_msg1_summary, R.drawable.oobe1_icon),
                Triple(R.string.oobe_onboard_msg2_title, R.string.oobe_onboard_msg2_summary, R.drawable.oobe2_icon),
                Triple(R.string.oobe_onboard_msg3_title, R.string.oobe_onboard_msg3_summary, R.drawable.oobe3_icon),
            )
        tipsData.forEach { (titleRes, summaryRes, iconRes) ->
            OnboardingTipsItemView(this).apply {
                setIcon(iconRes)
                title = getString(titleRes)
                summary = getString(summaryRes)
                binding.oobeIntroTipsContainer.addView(this, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            }
        }
    }

    private fun initToSView() {
        val tos = getString(R.string.tos)
        val tosText = getString(R.string.oobe_tos_text, tos)
        val spanned =
            buildTosSpannable(tosText, tos) {
                AlertDialog
                    .Builder(this)
                    .setTitle(getString(R.string.tos))
                    .setMessage(getString(R.string.tos_content))
                    .setPositiveButton(R.string.ok) { dialog: DialogInterface, _: Int -> dialog.dismiss() }
                    .show()
            }
        binding.oobeIntroFooterTosText.text = spanned
        binding.oobeIntroFooterTosText.movementMethod = LinkMovementMethod.getInstance()
        binding.oobeIntroFooterTosText.highlightColor = Color.TRANSPARENT
    }

    private fun initFooterButton() {
        if (resources.configuration.screenWidthDp < MIN_FULL_BUTTON_WIDTH_DP) {
            binding.oobeIntroFooterButton.layoutParams.width = MATCH_PARENT
        }
        binding.oobeIntroFooterButton.setOnClickListener { viewModel.onAcceptTos() }
    }

    companion object {
        private const val MIN_FULL_BUTTON_WIDTH_DP = 360
    }
}

/**
 * Builds a [SpannableString] from [tosText] where the last occurrence of [tos] is a clickable span
 * that invokes [onClick]. [tos] must appear in [tosText]; every locale's terms string holds it.
 */
internal fun buildTosSpannable(
    tosText: String,
    tos: String,
    onClick: () -> Unit,
): SpannableString {
    val tosIndex = tosText.lastIndexOf(tos)
    return SpannableString(tosText).apply {
        setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) = onClick()
            },
            tosIndex,
            tosIndex + tos.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
    }
}
