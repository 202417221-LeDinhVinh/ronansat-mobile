package com.ronansat.mobile.ui.liveroom

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ronansat.mobile.R
import com.ronansat.mobile.mqtt.LiveMessage
import com.ronansat.mobile.mqtt.LiveMessageType

/**
 * Three view types: announcement card, countdown row with remaining minutes, and chat bubble.
 * Syllabus: Ch10 Advanced RecyclerView
 * Syllabus: Ch13 IoT
 */
class LiveMessageAdapter : ListAdapter<LiveMessage, LiveMessageAdapter.Holder>(Diff()) {

    class Holder(val view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int): Int = when (getItem(position).type) {
        LiveMessageType.ANNOUNCEMENT -> 0
        LiveMessageType.COUNTDOWN -> 1
        LiveMessageType.CHAT -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val layout = when (viewType) {
            0 -> R.layout.item_live_announcement
            1 -> R.layout.item_live_countdown
            else -> R.layout.item_live_chat
        }
        return Holder(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val message = getItem(position)
        val context = holder.view.context
        val sender = if (message.sender.isBlank()) context.getString(R.string.live_sender_unknown) else message.sender
        when (message.type) {
            LiveMessageType.ANNOUNCEMENT -> {
                holder.view.findViewById<android.widget.TextView>(R.id.announcementSender).text =
                    context.getString(R.string.live_announcement_sender, sender)
                holder.view.findViewById<android.widget.TextView>(R.id.announcementText).text = message.text
            }
            LiveMessageType.COUNTDOWN -> {
                val minutes = message.text.trim().toIntOrNull()
                holder.view.findViewById<android.widget.TextView>(R.id.countdownText).text =
                    if (minutes == null) message.text else context.getString(R.string.live_countdown_minutes, minutes)
                holder.view.findViewById<android.widget.TextView>(R.id.countdownSender).text =
                    context.getString(R.string.live_announcement_sender, sender)
            }
            LiveMessageType.CHAT -> {
                holder.view.findViewById<android.widget.TextView>(R.id.chatSender).text = sender
                holder.view.findViewById<android.widget.TextView>(R.id.chatText).text = message.text
            }
        }
    }

    class Diff : DiffUtil.ItemCallback<LiveMessage>() {
        override fun areItemsTheSame(oldItem: LiveMessage, newItem: LiveMessage): Boolean =
            oldItem.sentAt == newItem.sentAt && oldItem.text == newItem.text &&
                oldItem.sender == newItem.sender && oldItem.type == newItem.type

        override fun areContentsTheSame(oldItem: LiveMessage, newItem: LiveMessage): Boolean = oldItem == newItem
    }
}
