package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class NotificationRulesTest {
    private val night = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))

    @Test
    fun `the night goes on after midnight and ends at its last minute`() {
        val hours = listOf("21:59", "22:00", "23:59", "00:00", "06:59", "07:00", "12:00")

        assertEquals(
            listOf(false, true, true, true, true, false, false),
            hours.map { night.contains(ZonedDateTime.parse("2026-12-27T$it:00+01:00")) },
        )
    }

    @Test
    fun `quiet hours in one day do not touch the night`() {
        val lunch = QuietHours(start = LocalTime.of(12, 0), end = LocalTime.of(13, 0))

        val hours = listOf("11:59", "12:00", "12:59", "13:00", "00:00")
        assertEquals(
            listOf(false, true, true, false, false),
            hours.map { lunch.contains(ZonedDateTime.parse("2026-12-27T$it:00Z")) },
        )
    }

    /** 2026-12-25 is a Friday. Its night ends on Saturday, and the one of Sunday is not chosen. */
    @Test
    fun `a night belongs to the day on which it starts`() {
        val weekend = night.copy(days = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY))
        val times = listOf("25T03:00", "25T23:00", "26T03:00", "26T23:00", "27T03:00", "27T23:00", "28T03:00")

        assertEquals(
            listOf(false, true, true, true, true, false, false),
            times.map { weekend.contains(ZonedDateTime.parse("2026-12-$it:00Z")) },
        )
    }

    @Test
    fun `the same start and end is the whole day`() {
        val sunday = QuietHours(LocalTime.of(8, 0), LocalTime.of(8, 0), days = setOf(DayOfWeek.SUNDAY))
        val times = listOf("27T07:59", "27T08:00", "28T07:59", "28T08:00")

        assertEquals(
            listOf(false, true, true, false),
            times.map { sunday.contains(ZonedDateTime.parse("2026-12-$it:00Z")) },
        )
    }

    @Test
    fun `the hours follow the clock of the place where the phone is`() {
        val moment = Instant.parse("2026-12-27T21:30:00Z")

        assertTrue(night.contains(moment.atZone(BERLIN)))
        assertFalse(night.contains(moment.atZone(ZoneId.of("Europe/London"))))
        assertFalse(night.contains(moment.atZone(ZoneId.of("America/New_York"))))
    }

    /** On 2026-03-29 the clocks in Berlin go from 2:00 to 3:00, and on 2026-10-25 from 3:00 back to 2:00. */
    @Test
    fun `the hours end at the same time on the wall when the clocks change`() {
        val short = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(2, 30))
        val spring = listOf("2026-03-29T00:59:00Z", "2026-03-29T01:00:00Z")
        val autumn =
            listOf("2026-10-25T00:29:00Z", "2026-10-25T00:30:00Z", "2026-10-25T01:29:00Z", "2026-10-25T01:30:00Z")

        assertEquals(listOf(true, false), spring.map { short.contains(Instant.parse(it).atZone(BERLIN)) })
        assertEquals(listOf(true, false, true, false), autumn.map { short.contains(Instant.parse(it).atZone(BERLIN)) })
    }

    @Test
    fun `at night only a critical alert makes a sound`() {
        val rules = NotificationRules(quietHours = night)
        val day = ZonedDateTime.parse("2026-12-27T12:00:00Z")

        assertEquals(
            listOf(Delivery.SOUND, Delivery.SOUND, Delivery.SILENT, Delivery.SOUND),
            AlertSeverity.entries.map { rules.deliveryOf(it, day) },
        )
        assertEquals(
            listOf(Delivery.SOUND, Delivery.SILENT, Delivery.SILENT, Delivery.SILENT),
            AlertSeverity.entries.map { rules.deliveryOf(it, day.withHour(23)) },
        )
        assertEquals(Delivery.SOUND, NotificationRules().deliveryOf(AlertSeverity.WARNING, day.withHour(23)))
    }

    @Test
    fun `the rule of the user replaces the default of one severity`() {
        val rule = SeverityRule(usual = Delivery.SILENT, quiet = Delivery.NONE)
        val rules = NotificationRules(mapOf(AlertSeverity.CRITICAL to rule), quietHours = night)
        val day = ZonedDateTime.parse("2026-12-27T12:00:00Z")

        assertEquals(Delivery.SILENT, rules.deliveryOf(AlertSeverity.CRITICAL, day))
        assertEquals(Delivery.NONE, rules.deliveryOf(AlertSeverity.CRITICAL, day.withHour(23)))
        assertEquals(Delivery.SOUND, rules.deliveryOf(AlertSeverity.WARNING, day))
    }

    @Test
    fun `a write from the lock screen needs the setting and no app lock`() {
        val open = NotificationRules(areLockScreenActionsEnabled = true)

        val writes = listOf(NotificationAction.ACKNOWLEDGE, NotificationAction.SILENCE_ONE_HOUR)
        writes.forEach { action ->
            assertTrue(NotificationRules().needsUnlock(action, isAppLockEnabled = false))
            assertTrue(open.needsUnlock(action, isAppLockEnabled = true))
            assertFalse(open.needsUnlock(action, isAppLockEnabled = false))
        }
    }

    @Test
    fun `the rules are the same after they were saved`() {
        val severities = mapOf(AlertSeverity.INFO to SeverityRule(Delivery.NONE, Delivery.NONE))
        val rules = NotificationRules(severities, night.copy(days = setOf(DayOfWeek.MONDAY)), true)

        assertEquals(rules, Json.decodeFromString<NotificationRules>(Json.encodeToString(rules)))
        assertEquals(NotificationRules(), Json.decodeFromString<NotificationRules>("{}"))
    }
}
