package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object DateUtils {
    private const val MS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val tzOffset = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + tzOffset) / MS_PER_DAY
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochDay * MS_PER_DAY
        val tzOffset = cal.timeZone.getOffset(cal.timeInMillis)
        cal.timeInMillis = epochDay * MS_PER_DAY - tzOffset
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun millisToEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val tzOffset = cal.timeZone.getOffset(millis)
        return (millis + tzOffset) / MS_PER_DAY
    }

    fun formatFullDate(epochDay: Long): String {
        val sdf = SimpleDateFormat("EEE, d MMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatShortDate(epochDay: Long): String {
        val sdf = SimpleDateFormat("d MMM", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatDayNumber(epochDay: Long): String {
        val sdf = SimpleDateFormat("d", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatDayOfWeekShort(epochDay: Long): String {
        val sdf = SimpleDateFormat("EEE", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatMonthYear(epochDay: Long): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatCurrentClock(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(nowMillis))
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM, hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDurationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatSecondsTimer(totalSeconds: Long): String {
        val clamped = max(0L, totalSeconds)
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return if (h > 0) {
            String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ENGLISH, "%02d:%02d", m, s)
        }
    }

    fun greetingForHour(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String = when (hour) {
        in 4..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Late-night focus"
    }

    fun daysUntil(targetEpochDay: Long): Long = targetEpochDay - todayEpochDay()

    fun monthGridDays(anchorEpochDay: Long): List<Long?> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochDayToMillis(anchorEpochDay)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=0
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val startEpoch = millisToEpochDay(cal.timeInMillis)
        val cells = mutableListOf<Long?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (i in 0 until daysInMonth) {
            cells.add(startEpoch + i)
        }
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    fun weekDaysStarting(today: Long): List<Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = epochDayToMillis(today) }
        val offsetFromMonday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val monday = today - offsetFromMonday
        return (0..6).map { monday + it }
    }

    fun parseIsoDateToEpochDay(iso: String): Long? {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply { isLenient = false }
            val date = sdf.parse(iso.trim()) ?: return null
            millisToEpochDay(date.time)
        }.getOrNull()
    }

    fun epochDayToIso(epochDay: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }
}
