package com.example

import com.example.model.HydrationReminderInterval
import com.example.util.HydrationReminderManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationReminderScheduleTest {

    private val minuteMs = 60_000L

    @Test
    fun `legacy 30 and 60 minute intervals upgrade to 3 hours`() {
        assertEquals(
            HydrationReminderInterval.THREE_HOURS,
            HydrationReminderInterval.fromMinutes(30)
        )
        assertEquals(
            HydrationReminderInterval.THREE_HOURS,
            HydrationReminderInterval.fromMinutes(60)
        )
    }

    @Test
    fun `supported intervals are preserved`() {
        assertEquals(HydrationReminderInterval.TWO_HOURS, HydrationReminderInterval.fromMinutes(120))
        assertEquals(HydrationReminderInterval.THREE_HOURS, HydrationReminderInterval.fromMinutes(180))
        assertEquals(HydrationReminderInterval.FOUR_HOURS, HydrationReminderInterval.fromMinutes(240))
        assertEquals(HydrationReminderInterval.SIX_HOURS, HydrationReminderInterval.fromMinutes(360))
    }

    @Test
    fun `shouldSendReminder allows first send when no previous timestamp`() {
        assertTrue(HydrationReminderManager.shouldSendReminder(nowMs = 1_000_000L, lastSentMs = 0L, intervalMinutes = 180))
    }

    @Test
    fun `shouldSendReminder blocks early sends on 2 hour interval`() {
        val lastSent = 10_000_000L
        assertFalse(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent + 60 * minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 120
            )
        )
        assertFalse(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent + 100 * minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 120
            )
        )
    }

    @Test
    fun `shouldSendReminder allows send at tolerance boundary on 2 hour interval`() {
        val lastSent = 10_000_000L
        assertTrue(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent + 110 * minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 120
            )
        )
    }

    @Test
    fun `shouldSendReminder enforces cooldown on 3 hour interval`() {
        val lastSent = 10_000_000L
        assertFalse(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent + 160 * minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 180
            )
        )
        assertTrue(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent + 170 * minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 180
            )
        )
    }

    @Test
    fun `shouldSendReminder allows send when clock rolls back`() {
        val lastSent = 10_000_000L
        assertTrue(
            HydrationReminderManager.shouldSendReminder(
                nowMs = lastSent - minuteMs,
                lastSentMs = lastSent,
                intervalMinutes = 180
            )
        )
    }
}
