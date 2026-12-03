package com.example.nisehaplanner

import com.example.nisehaplanner.data.preferences.CustomReminder
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.worker.ReminderWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class ReminderScheduleDelayTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun dailyReminder_calculatesDelaySameDayAndNextDayCorrectly() {
        // Wednesday 2026-12-02 08:00 UTC -> target 10:30 UTC same day = 150 min
        val morningNow = millisFor(2026, Calendar.DECEMBER, 2, 8, 0)
        val sameDayDelay = ReminderWorker.calculateInitialDelayMillis(
            dayOfWeek = 0,
            hour = 10,
            minute = 30,
            nowMillis = morningNow,
            timeZone = utc
        )
        assertEquals(TimeUnit.MINUTES.toMillis(150), sameDayDelay)

        // Evening 21:00 UTC -> target 06:00 UTC next morning = 9 hours
        val eveningNow = millisFor(2026, Calendar.DECEMBER, 2, 21, 0)
        val nextDayDelay = ReminderWorker.calculateInitialDelayMillis(
            dayOfWeek = 0,
            hour = 6,
            minute = 0,
            nowMillis = eveningNow,
            timeZone = utc
        )
        assertEquals(TimeUnit.HOURS.toMillis(9), nextDayDelay)
    }

    @Test
    fun weeklyReminder_targetsRequestedWeekdayAndWrapsPastSameDayTime() {
        // Wednesday 2026-12-02 09:00 UTC -> Saturday 2026-12-05 09:00 UTC = 3 days
        val wedMorning = millisFor(2026, Calendar.DECEMBER, 2, 9, 0)
        val saturdayDelay = ReminderWorker.calculateInitialDelayMillis(
            dayOfWeek = Calendar.SATURDAY,
            hour = 9,
            minute = 0,
            nowMillis = wedMorning,
            timeZone = utc
        )
        assertEquals(TimeUnit.DAYS.toMillis(3), saturdayDelay)

        // Wednesday 2026-12-02 10:00 UTC -> target Wednesday 09:00 UTC already passed -> 7 days - 1 hour
        val wedLate = millisFor(2026, Calendar.DECEMBER, 2, 10, 0)
        val wrappedDelay = ReminderWorker.calculateInitialDelayMillis(
            dayOfWeek = Calendar.WEDNESDAY,
            hour = 9,
            minute = 0,
            nowMillis = wedLate,
            timeZone = utc
        )
        assertEquals(TimeUnit.DAYS.toMillis(7) - TimeUnit.HOURS.toMillis(1), wrappedDelay)
    }

    @Test
    fun customReminderCodec_preservesCustomNameMessageDayAndTime() {
        val original = listOf(
            CustomReminder(
                id = 1,
                name = "የንስሐ ዝግጅት",
                message = "ሕሊናዬን መርምሬ ለንስሐ ልዘጋጅ",
                enabled = true,
                dayOfWeek = Calendar.SATURDAY,
                hour = 18,
                minute = 30
            ),
            CustomReminder(
                id = 2,
                name = "የምጽዋትና ጾም ማስታወሻ",
                message = "የዓርብን ጾም እና የምጽዋት ዕቅዴን አስታውሰኝ",
                enabled = false,
                dayOfWeek = Calendar.FRIDAY,
                hour = 7,
                minute = 15
            )
        )

        val encoded = UserPreferencesRepository.encodeRemindersJson(original)
        val decoded = UserPreferencesRepository.decodeRemindersJson(encoded)

        assertEquals(original, decoded)
        assertTrue(UserPreferencesRepository.decodeRemindersJson("invalid-json").isEmpty())
    }

    @Test
    fun builtInReminder_isNonRemovable_andRestoredIfMissing() {
        val defaultReminder = CustomReminder(
            id = CustomReminder.DEFAULT_REMINDER_ID,
            name = "የንስሐ ዝግጅት ማስታወሻ",
            enabled = false
        )
        val userReminder = CustomReminder(
            id = 2,
            name = "የጾም ማስታወሻ",
            enabled = true
        )

        assertFalse(defaultReminder.isRemovable)
        assertTrue(userReminder.isRemovable)
        assertEquals(2, UserPreferencesRepository.nextCustomReminderId(emptyList()))
        assertEquals(3, UserPreferencesRepository.nextCustomReminderId(listOf(defaultReminder, userReminder)))

        val restored = UserPreferencesRepository.ensureDefaultReminder(listOf(userReminder)) {
            defaultReminder
        }
        assertEquals(listOf(defaultReminder, userReminder), restored)

        val preserved = UserPreferencesRepository.ensureDefaultReminder(listOf(defaultReminder, userReminder)) {
            defaultReminder.copy(name = "fallback")
        }
        assertEquals(listOf(defaultReminder, userReminder), preserved)
    }
}
