package com.example.domain.util

import com.example.domain.model.MealType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object DateUtil {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    private val isoFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val isoUtcFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = utcZone
        }
    }
    private val displayDeFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("EE, dd. MMM yyyy", Locale.GERMANY)
    }
    private val shortDeFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("dd.MM.", Locale.GERMANY)
    }
    private val weekdayShortDeFormat: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("EE", Locale.GERMANY)
    }

    fun todayKey(): String = formatCalendar(Calendar.getInstance())

    fun daysAgoKey(daysAgo: Int): String = shiftKey(todayKey(), -daysAgo)

    fun shiftKey(dateKey: String, deltaDays: Int): String {
        val cal = parseCalendar(dateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatCalendar(cal)
    }

    fun daysBetween(startKey: String, endKey: String): Int {
        val start = parseCalendar(startKey) ?: return 0
        val end = parseCalendar(endKey) ?: return 0
        return ((end.timeInMillis - start.timeInMillis) / 86_400_000L).toInt()
    }

    fun formatDisplayLabelDe(dateKey: String): String {
        val today = todayKey()
        val yesterday = shiftKey(today, -1)
        val tomorrow = shiftKey(today, 1)
        return when (dateKey) {
            today -> "Heute"
            yesterday -> "Gestern"
            tomorrow -> "Morgen"
            else -> {
                val cal = parseCalendar(dateKey) ?: return dateKey
                displayDeFormat.get()?.format(cal.time) ?: dateKey
            }
        }
    }

    fun formatShortDe(dateKey: String): String {
        val cal = parseCalendar(dateKey) ?: return dateKey
        return shortDeFormat.get()?.format(cal.time) ?: dateKey
    }

    fun formatWeekdayShortDe(dateKey: String): String {
        val cal = parseCalendar(dateKey) ?: return dateKey
        return weekdayShortDeFormat.get()?.format(cal.time)?.replace(".", "")?.take(2) ?: dateKey
    }

    /**
     * Converts a YYYY-MM-DD key to UTC midnight epoch millis for Material3 DatePicker,
     * avoiding +/- 1 day shifts across timezones.
     */
    fun dateKeyToEpochMillis(dateKey: String): Long {
        val parsed = runCatching { isoUtcFormat.get()?.parse(dateKey) }.getOrNull()
        if (parsed != null) return parsed.time
        val nowLocal = Calendar.getInstance()
        return Calendar.getInstance(utcZone).apply {
            set(
                nowLocal.get(Calendar.YEAR),
                nowLocal.get(Calendar.MONTH),
                nowLocal.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Converts Material3 DatePicker UTC midnight epoch millis back to YYYY-MM-DD without timezone drift.
     */
    fun epochMillisToDateKey(millis: Long): String {
        val cal = Calendar.getInstance(utcZone).apply { timeInMillis = millis }
        return isoUtcFormat.get()?.format(cal.time) ?: "1970-01-01"
    }

    fun isValidDateKey(dateKey: String): Boolean = parseCalendar(dateKey) != null

    fun parseCalendar(dateKey: String): Calendar? {
        if (!DATE_KEY_REGEX.matches(dateKey)) return null
        return runCatching {
            val date = isoFormat.get()?.parse(dateKey) ?: return null
            Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }.getOrNull()
    }

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun detectMealForHour(hourOfDay: Int = currentHourOfDay()): MealType = when (hourOfDay) {
        in 5..10 -> MealType.FRUEHSTUECK
        in 11..14 -> MealType.MITTAGESSEN
        in 15..16 -> MealType.SNACKS
        in 17..21 -> MealType.ABENDESSEN
        else -> MealType.SNACKS
    }

    fun greetingForHour(hourOfDay: Int = currentHourOfDay()): String = when (hourOfDay) {
        in 5..10 -> "Guten Morgen"
        in 11..14 -> "Mahlzeit"
        in 15..17 -> "Guten Nachmittag"
        in 18..22 -> "Guten Abend"
        else -> "Gute Nacht"
    }

    fun resolveMealMode(mode: String, hourOfDay: Int = currentHourOfDay()): MealType =
        if (mode == MealType.AUTO_MODE) detectMealForHour(hourOfDay) else MealType.fromId(mode)

    private fun formatCalendar(cal: Calendar): String =
        isoFormat.get()?.format(cal.time) ?: "1970-01-01"

    private val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
}

object GermanNumberUtil {
    fun parseDecimal(input: String): Double? {
        val normalized = input.trim().replace(" ", "").replace(',', '.')
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun formatOneDecimal(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        val nf = NumberFormat.getNumberInstance(Locale.GERMANY).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }
        return nf.format(safe)
    }

    fun formatInt(value: Int): String =
        NumberFormat.getIntegerInstance(Locale.GERMANY).format(value)
}
