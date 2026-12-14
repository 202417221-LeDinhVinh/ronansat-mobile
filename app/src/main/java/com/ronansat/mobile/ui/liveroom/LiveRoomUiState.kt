package com.ronansat.mobile.ui.liveroom

import com.ronansat.mobile.mqtt.ConnectionState
import com.ronansat.mobile.mqtt.LiveMessage

/**
 * Immutable snapshot of the live room screen: connection status plus the rolling message list.
 *
 * Syllabus: Ch7 Unidirectional Data Flow with StateFlow
 */
data class LiveRoomUiState(
    val messages: List<LiveMessage> = emptyList(),
    val status: ConnectionState = ConnectionState.Disconnected,
)
