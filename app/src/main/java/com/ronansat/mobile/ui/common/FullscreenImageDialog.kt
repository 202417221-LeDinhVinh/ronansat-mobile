package com.ronansat.mobile.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.ronansat.mobile.R
import com.ronansat.mobile.databinding.DialogFullscreenImageBinding

/**
 * Full-screen image viewer opened by tapping a question diagram anywhere in the app.
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch11 Internet
 */
class FullscreenImageDialog : DialogFragment() {

    private var binding: DialogFullscreenImageBinding? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.ThemeOverlay_RonanSat_Dialog)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = DialogFullscreenImageBinding.inflate(inflater, container, false)
        binding = b
        BindingAdapters.setImageUrl(b.fullscreenImage, requireArguments().getString(ARG_URL))
        b.closeImageButton.setOnClickListener { dismiss() }
        return b.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    companion object {
        private const val ARG_URL = "image_url"

        /** Shows the dialog only when there is a real image to display. */
        fun show(manager: FragmentManager, url: String?) {
            if (url.isNullOrBlank()) return
            FullscreenImageDialog().apply {
                arguments = Bundle().apply { putString(ARG_URL, url) }
            }.show(manager, "fullscreen_image")
        }
    }
}
