package com.ronansat.mobile.ui.liveroom

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.databinding.FragmentLiveRoomBinding
import com.ronansat.mobile.mqtt.ConnectionState
import com.ronansat.mobile.ui.common.LifecycleLoggingFragment

/**
 * Join a live study room over MQTT and show announcements, countdowns and chat in one list.
 * Syllabus: Ch13 IoT
 */
class LiveRoomFragment : LifecycleLoggingFragment() {

    private var binding: FragmentLiveRoomBinding? = null

    private val viewModel: LiveRoomViewModel by viewModels {
        val app = requireActivity().application as RonanSatApp
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>, extras: androidx.lifecycle.viewmodel.CreationExtras): T {
                @Suppress("UNCHECKED_CAST")
                return LiveRoomViewModel(app.container) as T
            }
        }
    }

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
        b.roomInput.setText(R.string.live_room_default)

        val adapter = LiveMessageAdapter()
        b.messageList.layoutManager = LinearLayoutManager(requireContext())
        b.messageList.adapter = adapter
        viewModel.items.observe(viewLifecycleOwner) { messages -> adapter.submitList(messages) }
        viewModel.status.observe(viewLifecycleOwner) { state -> b.statusChip.text = statusText(state) }

        b.connectButton.setOnClickListener {
            val code = b.roomInput.text?.toString()?.trim().orEmpty()
            if (code.isEmpty()) {
                b.roomInput.error = getString(R.string.live_room_join_error)
            } else {
                b.roomInput.error = null
                viewModel.connect(code)
            }
        }
        b.disconnectButton.setOnClickListener { viewModel.disconnect() }
        b.sendButton.setOnClickListener {
            val text = b.messageInput.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                viewModel.publish(text)
                b.messageInput.text?.clear()
            }
        }
    }

    private fun statusText(state: ConnectionState): String = when (state) {
        ConnectionState.Disconnected -> getString(R.string.live_state_disconnected)
        ConnectionState.Connecting -> getString(R.string.live_state_connecting)
        ConnectionState.Connected -> getString(R.string.live_state_connected)
        is ConnectionState.Error -> getString(R.string.live_state_error, state.message)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
