package com.uniattend.nfc.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtils {
    private val isoDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val hmFmt = SimpleDateFormat("HH:mm", Locale.US)
    private val hmsFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val fullDateTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun todayIso(): String = isoDateFmt.format(Date())

    fun nowHm(): String = hmFmt.format(Date())

    fun nowHms(): String = hmsFmt.format(Date())

    fun formatMillis(millis: Long): String = fullDateTimeFmt.format(Date(millis))

    fun formatMillisTime(millis: Long): String = hmFmt.format(Date(millis))

    /** 1 = Sunday .. 7 = Saturday */
    fun todayDayOfWeek(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.DAY_OF_WEEK) // Calendar.SUNDAY is 1 .. SATURDAY is 7
    }

    fun dayOfWeekFromIso(isoDate: String): Int {
        return try {
            val d = isoDateFmt.parse(isoDate) ?: return todayDayOfWeek()
            val cal = Calendar.getInstance()
            cal.time = d
            cal.get(Calendar.DAY_OF_WEEK)
        } catch (_: Exception) {
            todayDayOfWeek()
        }
    }

    fun dayName(dayOfWeek: Int, isAr: Boolean): String = when (dayOfWeek) {
        1 -> if (isAr) "الأحد" else "Sunday"
        2 -> if (isAr) "الاثنين" else "Monday"
        3 -> if (isAr) "الثلاثاء" else "Tuesday"
        4 -> if (isAr) "الأربعاء" else "Wednesday"
        5 -> if (isAr) "الخميس" else "Thursday"
        6 -> if (isAr) "الجمعة" else "Friday"
        7 -> if (isAr) "السبت" else "Saturday"
        else -> ""
    }

    fun stageLabel(stage: Int, isAr: Boolean): String = if (isAr) {
        when (stage) {
            1 -> "الأولى"
            2 -> "الثانية"
            3 -> "الثالثة"
            4 -> "الرابعة"
            5 -> "الخامسة"
            else -> stage.toString()
        }
    } else {
        "Stage $stage"
    }

    fun parseMinutesOfDay(hm: String): Int? {
        val parts = hm.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun isLate(startHm: String, graceMinutes: Int, currentHm: String = nowHm()): Boolean {
        val start = parseMinutesOfDay(startHm) ?: return false
        val current = parseMinutesOfDay(currentHm) ?: return false
        return current > start + graceMinutes
    }

    fun weekStartIso(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        return isoDateFmt.format(cal.time)
    }

    fun monthStartIso(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return isoDateFmt.format(cal.time)
    }
}
