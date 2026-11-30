package io.github.nadfri.nadfriptv.core.network.xmltv

/**
 * XMLTV dates: `20261130183000 +0100`, sometimes without seconds or without offset (then UTC).
 * Parsed by hand: `java.time` needs API 26 and the app starts at API 24.
 */
internal object XmltvTime {
    /** Epoch milliseconds, or null when the text is not a date. */
    fun parse(text: String?): Long? {
        val value = text?.trim().orEmpty()
        val digits = value.takeWhile { it.isDigit() }
        val seconds = if (digits.length >= MIN_DIGITS) localSeconds(digits) else null
        val offset = offsetSeconds(value.substring(digits.length).trim())
        return if (seconds == null || offset == null) null else (seconds - offset) * MILLIS
    }

    /** `yyyyMMddHHmm[ss]` as seconds since the epoch, before applying the offset; null when out of range. */
    private fun localSeconds(digits: String): Long? {
        val year = digits.take(YEAR_DIGITS).toInt()
        // Month, day, hour, minute and the optional second, two digits each.
        val parts =
            digits
                .drop(YEAR_DIGITS)
                .chunked(2)
                .filter { it.length == 2 }
                .map { it.toInt() }
        val month = parts[0]
        val day = parts[1]
        val clock = Clock(hour = parts[2], minute = parts[CLOCK_MINUTE], second = parts.getOrElse(CLOCK_SECOND) { 0 })
        val valid = month in MONTHS && day in DAYS && clock.isValid
        return if (valid) daysFromCivil(year, month, day) * DAY_S + clock.seconds else null
    }

    private class Clock(val hour: Int, val minute: Int, val second: Int) {
        val isValid get() = hour in HOURS && minute in MINUTES && second in SECONDS
        val seconds get() = hour * HOUR_S + minute * MINUTE_S + second
    }

    /** `+0100` → 3600; empty or `Z` → 0; anything else is invalid. */
    private fun offsetSeconds(text: String): Long? {
        if (text.isEmpty() || text == "Z") return 0
        val sign =
            when (text.first()) {
                '+' -> 1
                '-' -> -1
                else -> null
            }
        val digits = text.substring(1).replace(":", "")
        val valid = digits.length == OFFSET_DIGITS && digits.all { it.isDigit() }
        return sign?.takeIf { valid }?.let {
            it *
                (digits.take(2).toLong() * HOUR_S + digits.takeLast(2).toLong() * MINUTE_S)
        }
    }

    /** Days since 1970-01-01 in the proleptic Gregorian calendar (H. Hinnant's algorithm). */
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - YEARS_PER_ERA + 1) / YEARS_PER_ERA
        val yearOfEra = y - era * YEARS_PER_ERA
        val shiftedMonth = (month + if (month > 2) -3 else 9).toLong()
        val dayOfYear = (MONTH_DAYS_FACTOR * shiftedMonth + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * DAYS_PER_YEAR + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * DAYS_PER_ERA + dayOfEra - EPOCH_SHIFT_DAYS
    }

    private const val MIN_DIGITS = 12
    private const val YEAR_DIGITS = 4
    private const val CLOCK_MINUTE = 3
    private const val CLOCK_SECOND = 4
    private val MONTHS = 1..12
    private val DAYS = 1..31
    private val HOURS = 0..23
    private val MINUTES = 0..59

    /** 60 for a leap second. */
    private val SECONDS = 0..60
    private const val OFFSET_DIGITS = 4
    private const val MILLIS = 1_000L
    private const val MINUTE_S = 60L
    private const val HOUR_S = 3_600L
    private const val DAY_S = 86_400L
    private const val YEARS_PER_ERA = 400L
    private const val DAYS_PER_YEAR = 365L
    private const val DAYS_PER_ERA = 146_097L
    private const val MONTH_DAYS_FACTOR = 153L
    private const val EPOCH_SHIFT_DAYS = 719_468L
}
