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
        if (digits.length < MIN_DIGITS) return null
        val year = digits.substring(0, 4).toInt()
        val month = digits.substring(4, 6).toInt()
        val day = digits.substring(6, 8).toInt()
        val hour = digits.substring(8, 10).toInt()
        val minute = digits.substring(10, 12).toInt()
        val second = if (digits.length >= SECONDS_DIGITS) digits.substring(12, 14).toInt() else 0
        if (month !in 1..12 || day !in 1..31 || hour > 23 || minute > 59 || second > 60) return null
        val offset = offsetSeconds(value.substring(digits.length).trim()) ?: return null
        val seconds = daysFromCivil(year, month, day) * DAY_S + hour * HOUR_S + minute * MINUTE_S + second - offset
        return seconds * MILLIS
    }

    /** `+0100` → 3600; empty or `Z` → 0; anything else is invalid. */
    private fun offsetSeconds(text: String): Long? {
        if (text.isEmpty() || text == "Z") return 0
        val sign =
            when (text.first()) {
                '+' -> 1
                '-' -> -1
                else -> return null
            }
        val digits = text.substring(1).replace(":", "")
        if (digits.length != OFFSET_DIGITS || !digits.all { it.isDigit() }) return null
        return sign * (digits.substring(0, 2).toLong() * HOUR_S + digits.substring(2, 4).toLong() * MINUTE_S)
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
    private const val SECONDS_DIGITS = 14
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
