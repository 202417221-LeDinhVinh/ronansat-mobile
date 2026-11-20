package com.ronansat.mobile.mqtt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Exercises the production org.json parser used for every MQTT payload.
 * Syllabus: Ch13 IoT
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LiveMessageParserTest {

    @Test
    fun parsesAnnouncementWithAllFields() {
        val message = LiveMessage.parse(
            """{"type":"announcement","text":"Doors open at 9","sender":"Coach Lee","sentAt":1700000000000}"""
        )!!
        assertEquals(LiveMessageType.ANNOUNCEMENT, message.type)
        assertEquals("Doors open at 9", message.text)
        assertEquals("Coach Lee", message.sender)
        assertEquals(1700000000000L, message.sentAt)
    }

    @Test
    fun parsesCountdownAndChatTypes() {
        assertEquals(LiveMessageType.COUNTDOWN, LiveMessage.parse("""{"type":"countdown","text":"15","sender":"timer","sentAt":1}""")!!.type)
        val chat = LiveMessage.parse("""{"type":"chat","text":"Ready?","sender":"Sam","sentAt":2}""")!!
        assertEquals(LiveMessageType.CHAT, chat.type)
        assertEquals("Ready?", chat.text)
    }

    @Test
    fun invalidJsonReturnsNull() {
        assertNull(LiveMessage.parse("not json"))
        assertNull(LiveMessage.parse("""{"type":"announcement","text":"Hi","sentAt":1"""))
        assertNull(LiveMessage.parse(""))
    }

    @Test
    fun unknownTypeMissingTextOrMissingTimestampReturnNull() {
        assertNull(LiveMessage.parse("""{"type":"poll","text":"Hi","sender":"A","sentAt":1}"""))
        assertNull(LiveMessage.parse("""{"type":"chat","text":"","sender":"A","sentAt":1}"""))
        assertNull(LiveMessage.parse("""{"type":"chat","text":"Hi","sender":"A"}"""))
    }

    @Test
    fun blankSenderIsKeptForTheAdapterToLocaliseAndJsonRoundTrips() {
        val parsed = LiveMessage.parse("""{"type":"chat","text":"Hi","sender":"","sentAt":7}""")!!
        assertEquals("", parsed.sender)

        val original = LiveMessage(LiveMessageType.ANNOUNCEMENT, "Start now", "Coach", 42L)
        val restored = LiveMessage.parse(original.toJson())!!
        assertEquals(original, restored)
    }
}
