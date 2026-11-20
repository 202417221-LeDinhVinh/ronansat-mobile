package com.ronansat.mobile.ui.liveroom

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.ronansat.mobile.R
import com.ronansat.mobile.databinding.FragmentLiveRoomBinding
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Join a live study room.
 *
 * Syllabus: Ch5 Basic GUI
 */
class LiveRoomFragment : LifecycleLoggingFragment() {

    private var binding: FragmentLiveRoomBinding? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val b = FragmentLiveRoomBinding.inflate(inflater, container, false)
        binding = b
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = binding ?: return
        b.statusText.text = getString(R.string.live_room_status_empty)
        b.joinButton.setOnClickListener {
            val code = b.roomInput.text?.toString()?.trim().orEmpty()
            if (code.isEmpty()) {
                b.roomInput.error = getString(R.string.live_room_join_error)
            } else {
                b.roomInput.error = null
                b.statusText.text = getString(R.string.live_room_joined, code)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
