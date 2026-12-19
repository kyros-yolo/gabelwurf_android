package com.example.domain.util

import com.example.domain.model.MealType
import java.util.Calendar

/**
 * High-performance date utility using pure integer Gregorian epoch-day math
 * (Howard Hinnant's algorithm). Zero SimpleDateFormat/Calendar allocations
 * in hot paths, 100% thread-safe, and DST/timezone-bug proof.
 */
object DateUtil {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val WEEKDAYS_DE = arrayOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    private val MONTHS_SHORT_DE = arrayOf(
        "Jan.", "Feb.", "März", "Apr.", "Mai", "Juni",
        "Juli", "Aug.", "Sep.", "Okt.", "Nov.", "Dez."
    )

    fun todayKey(): String {
        val cal = Calendar.getInstance()
        return formatYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun daysAgoKey(daysAgo: Int): String = shiftKey(todayKey(), -daysAgo)

    fun shiftKey(dateKey: String, deltaDays: Int): String {
        val epochDay = parseEpochDay(dateKey) ?: todayEpochDay()
        return epochDayToKey(epochDay + deltaDays.toLong())
    }

    fun daysBetween(startKey: String, endKey: String): Int {
        val start = parseEpochDay(startKey) ?: return 0
        val end = parseEpochDay(endKey) ?: return 0
        return (end - start).toInt()
    }

    fun formatDisplayLabelDe(dateKey: String): String {
        val today = todayEpochDay()
        val target = parseEpochDay(dateKey) ?: return dateKey
        return when (target - today) {
            0L -> "Heute"
            -1L -> "Gestern"
            1L -> "Morgen"
            else -> {
                val (y, m, d) = epochDayToYmd(target)
                val dow = dayOfWeekIndex(target)
                val dayStr = if (d < 10) "0$d" else "$d"
                "${WEEKDAYS_DE[dow]}, $dayStr. ${MONTHS_SHORT_DE[m - 1]} $y"
            }
        }
    }

    fun formatShortDe(dateKey: String): String {
        if (dateKey.length == 10 && dateKey[4] == '-' && dateKey[7] == '-') {
            return "${dateKey[8]}${dateKey[9]}.${dateKey[5]}${dateKey[6]}."
        }
        return dateKey
    }

    fun formatWeekdayShortDe(dateKey: String): String {
        val epochDay = parseEpochDay(dateKey) ?: return dateKey
        return WEEKDAYS_DE[dayOfWeekIndex(epochDay)]
    }

    /**
     * Converts a YYYY-MM-DD key to UTC midnight epoch millis for Material3 DatePicker,
     * avoiding +/- 1 day shifts across timezones.
     */
    fun dateKeyToEpochMillis(dateKey: String): Long {
        val epochDay = parseEpochDay(dateKey) ?: todayEpochDay()
        return epochDay * MILLIS_PER_DAY
    }

    /**
     * Converts Material3 DatePicker UTC midnight epoch millis back to YYYY-MM-DD without timezone drift.
     */
    fun epochMillisToDateKey(millis: Long): String {
        val epochDay = Math.floorDiv(millis, MILLIS_PER_DAY)
        return epochDayToKey(epochDay)
    }

    fun isValidDateKey(dateKey: String): Boolean = parseEpochDay(dateKey) != null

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

    private fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return ymdToEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun parseEpochDay(dateKey: String): Long? {
        if (dateKey.length != 10 || dateKey[4] != '-' || dateKey[7] != '-') return null
        val y = parseFixedDigits(dateKey, 0, 4) ?: return null
        val m = parseFixedDigits(dateKey, 5, 2) ?: return null
        val d = parseFixedDigits(dateKey, 8, 2) ?: return null
        if (y !in 1900..2200 || m !in 1..12 || d < 1) return null
        val maxDay = daysInMonth(y, m)
        if (d > maxDay) return null
        return ymdToEpochDay(y, m, d)
    }

    private fun parseFixedDigits(s: String, start: Int, len: Int): Int? {
        var acc = 0
        for (i in start until start + len) {
            val c = s[i]
            if (c !in '0'..'9') return null
            acc = acc * 10 + (c - '0')
        }
        return acc
    }

    private fun isLeapYear(y: Int): Boolean =
        (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0)

    private fun daysInMonth(y: Int, m: Int): Int = when (m) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(y)) 29 else 28
        else -> 0
    }

    // Howard Hinnant: civil date (year, month 1..12, day 1..31) -> days since 1970-01-01
    private fun ymdToEpochDay(year: Int, month: Int, day: Int): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + if (m > 2L) -3L else 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    // Howard Hinnant: days since 1970-01-01 -> Triple(year, month 1..12, day 1..31)
    private fun epochDayToYmd(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719468L
        val era = (if (z >= 0L) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        var y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        if (m <= 2L) y += 1L
        return Triple(y.toInt(), m.toInt(), d.toInt())
    }

    private fun epochDayToKey(epochDay: Long): String {
        val (y, m, d) = epochDayToYmd(epochDay)
        return formatYmd(y, m, d)
    }

    private fun formatYmd(y: Int, m: Int, d: Int): String = buildString(10) {
        append(y)
        append('-')
        if (m < 10) append('0')
        append(m)
        append('-')
        if (d < 10) append('0')
        append(d)
    }

    // 1970-01-01 was Thursday (index 3 when Monday = 0..Sunday = 6)
    private fun dayOfWeekIndex(epochDay: Long): Int =
        Math.floorMod(epochDay + 3L, 7L).toInt()
}

object GermanNumberUtil {
    fun parseDecimal(input: String): Double? {
        val normalized = input.trim().replace(" ", "").replace(',', '.')
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun formatOneDecimal(value: Double): String {
        val safe = if (value.isFinite()) value else 0.0
        val scaled = kotlin.math.round(safe * 10.0).toLong()
        if (scaled == 0L) return "0"
        val negative = scaled < 0L
        val absScaled = if (negative) -scaled else scaled
        val intPart = absScaled / 10L
        val decPart = absScaled % 10L
        val intStr = formatLongGrouped(intPart)
        return when {
            decPart == 0L && !negative -> intStr
            decPart == 0L -> "-$intStr"
            !negative -> "$intStr,$decPart"
            else -> "-$intStr,$decPart"
        }
    }

    fun formatInt(value: Int): String =
        if (value in -999..999) value.toString()
        else if (value < 0) "-${formatLongGrouped(-(value.toLong()))}"
        else formatLongGrouped(value.toLong())

    private fun formatLongGrouped(absValue: Long): String {
        val raw = absValue.toString()
        val len = raw.length
        if (len <= 3) return raw
        val sb = StringBuilder(len + (len - 1) / 3)
        val firstGroup = len % 3
        if (firstGroup > 0) {
            sb.append(raw, 0, firstGroup)
        }
        var i = firstGroup
        while (i < len) {
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(raw, i, i + 3)
            i += 3
        }
        return sb.toString()
    }
}
