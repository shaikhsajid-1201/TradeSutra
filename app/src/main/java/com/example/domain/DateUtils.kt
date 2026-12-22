package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val isWeekend: Boolean
)

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDayFormat get() = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    private val shortDateFormat get() = SimpleDateFormat("dd MMM", Locale.US)
    private val monthYearFormat get() = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val timeFormat get() = SimpleDateFormat("HH:mm", Locale.US)
    private val dayOfWeekFormat get() = SimpleDateFormat("EEE", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun dateKeyFromMillis(millis: Long): String = keyFormat.format(Date(millis))

    fun displayDate(dateKey: String): String {
        return runCatching {
            val date = keyFormat.parse(dateKey) ?: return dateKey
            displayDayFormat.format(date)
        }.getOrDefault(dateKey)
    }

    fun shortDate(dateKey: String): String {
        return runCatching {
            val date = keyFormat.parse(dateKey) ?: return dateKey
            shortDateFormat.format(date)
        }.getOrDefault(dateKey)
    }

    fun monthYearLabel(year: Int, monthZeroIndexed: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun monthPrefix(year: Int, monthZeroIndexed: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroIndexed + 1)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun shiftMonth(year: Int, monthZeroIndexed: Int, delta: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysAgoKey(daysAgo: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return keyFormat.format(cal.time)
    }

    fun millisDaysAgo(daysAgo: Int, hourOfDay: Int = 10, minute: Int = 15): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun currentWeekStartKey(): String {
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return keyFormat.format(cal.time)
    }

    fun quarterStartKey(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val qStart = (month / 3) * 3
        cal.set(Calendar.MONTH, qStart)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return keyFormat.format(cal.time)
    }

    fun financialYearStartKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0=Jan, 3=Apr
        val fyYear = if (month >= Calendar.APRIL) year else year - 1
        return String.format(Locale.US, "%04d-04-01", fyYear)
    }

    fun timeLabel(millis: Long): String = timeFormat.format(Date(millis))

    fun hourOfDay(millis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun dayOfWeekShort(dateKey: String): String {
        return runCatching {
            val d = keyFormat.parse(dateKey) ?: return "—"
            dayOfWeekFormat.format(d)
        }.getOrDefault("—")
    }

    fun dayOfWeekIndexMondayZero(dateKey: String): Int {
        return runCatching {
            val d = keyFormat.parse(dateKey) ?: return 0
            val cal = Calendar.getInstance().apply { time = d }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
        }.getOrDefault(0)
    }

    fun daysBetween(olderKey: String, newerKey: String): Int {
        return runCatching {
            val a = keyFormat.parse(olderKey)?.time ?: return 0
            val b = keyFormat.parse(newerKey)?.time ?: return 0
            ((b - a) / 86_400_000L).toInt()
        }.getOrDefault(0)
    }

    fun buildMonthGrid(year: Int, monthZeroIndexed: Int): List<CalendarDayCell> {
        val today = todayKey()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val firstDow = cal.get(Calendar.DAY_OF_WEEK)
        // Monday = 0 ... Sunday = 6
        val leadingEmpty = when (firstDow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
        val cursor = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingEmpty)
        }
        val result = ArrayList<CalendarDayCell>(totalCells)
        for (i in 0 until totalCells) {
            val key = keyFormat.format(cursor.time)
            val dow = cursor.get(Calendar.DAY_OF_WEEK)
            result.add(
                CalendarDayCell(
                    dateKey = key,
                    dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                    inCurrentMonth = cursor.get(Calendar.MONTH) == monthZeroIndexed,
                    isToday = key == today,
                    isWeekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
                )
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result
    }
}
