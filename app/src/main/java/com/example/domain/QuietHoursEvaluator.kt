package com.example.domain

import java.util.Calendar
import java.util.Locale

object QuietHoursEvaluator {

    /**
     * Checks whether [nowMinutesOfDay] (0..1439) falls inside the [startMinutesOfDay, endMinutesOfDay)
     * quiet window. Properly handles windows crossing midnight (e.g., 22:00 -> 07:00).
     */
    fun isInQuietHours(
        nowMinutesOfDay: Int,
        startMinutesOfDay: Int,
        endMinutesOfDay: Int
    ): Boolean {
        val now = ((nowMinutesOfDay % 1440) + 1440) % 1440
        val start = ((startMinutesOfDay % 1440) + 1440) % 1440
        val end = ((endMinutesOfDay % 1440) + 1440) % 1440

        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun isCurrentlyQuiet(
        startMinutesOfDay: Int,
        endMinutesOfDay: Int,
        calendar: Calendar = Calendar.getInstance()
    ): Boolean {
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return isInQuietHours(nowMinutes, startMinutesOfDay, endMinutesOfDay)
    }

    fun millisUntilQuietHoursEnd(
        startMinutesOfDay: Int,
        endMinutesOfDay: Int,
        now: Calendar = Calendar.getInstance()
    ): Long {
        if (!isCurrentlyQuiet(startMinutesOfDay, endMinutesOfDay, now)) return 0L

        val endHour = (endMinutesOfDay / 60).coerceIn(0, 23)
        val endMinute = (endMinutesOfDay % 60).coerceIn(0, 59)

        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, endHour)
            set(Calendar.MINUTE, endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val clamped = ((minutesOfDay % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }
}
