package com.ronansat.mobile.mqtt

import org.json.JSONObject

/**
 * The three kinds of message carried on a live room topic.
 * Syllabus: Ch13 IoT
 */
enum class LiveMessageType(val wire: String) {
    ANNOUNCEMENT("announcement"),
    COUNTDOWN("countdown"),
    CHAT("chat");

    companion object {
        fun fromWire(value: String?): LiveMessageType? = entries.firstOrNull { it.wire == value }
    }
}

/**
 * One JSON message on `ronansat/live/<roomCode>`: type, text, sender and Unix millisecond sentAt.
 * Syllabus: Ch13 IoT
 */
data class LiveMessage(
    val type: LiveMessageType,
    val text: String,
    val sender: String,
    val sentAt: Long,
) {
    /** Serialises this message for publishing. Syllabus: Ch13 IoT */
    fun toJson(): String = JSONObject()
        .put("type", type.wire)
        .put("text", text)
        .put("sender", sender)
        .put("sentAt", sentAt)
        .toString()

    companion object {
        /** Returns null for malformed JSON, unknown types or missing text. Syllabus: Ch13 IoT */
        fun parse(json: String): LiveMessage? {
            return try {
                val objectJson = JSONObject(json)
                val type = LiveMessageType.fromWire(objectJson.optString("type")) ?: return null
                val text = objectJson.optString("text")
                if (text.isBlank() || !objectJson.has("sentAt")) return null
                LiveMessage(
                    type = type,
                    text = text,
                    sender = objectJson.optString("sender"),
                    sentAt = objectJson.optLong("sentAt"),
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
