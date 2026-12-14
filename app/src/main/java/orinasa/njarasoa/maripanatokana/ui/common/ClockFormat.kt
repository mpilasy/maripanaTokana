// SPDX-FileCopyrightText: Orinasa Njarasoa
// SPDX-License-Identifier: AGPL-3.0-or-later

package orinasa.njarasoa.maripanatokana.ui.common

import android.content.Context
import android.text.format.DateFormat
import orinasa.njarasoa.maripanatokana.domain.model.ClockFormat
import java.text.SimpleDateFormat
import java.util.Locale

const val CLOCK_FORMAT_PREFS = "widget_prefs"
const val CLOCK_FORMAT_KEY = "settings_clock_format"

/** Resolves whether to display a 24-hour clock given the user preference and the device default. */
fun resolveUses24HourClock(clockFormat: ClockFormat, systemUses24: Boolean): Boolean = when (clockFormat) {
    ClockFormat.SYSTEM -> systemUses24
    ClockFormat.HOUR_12 -> false
    ClockFormat.HOUR_24 -> true
}

/** Reads the saved clock format preference from shared preferences, defaulting to [ClockFormat.SYSTEM]. */
fun readClockFormat(context: Context): ClockFormat {
    val stored = context.getSharedPreferences(CLOCK_FORMAT_PREFS, Context.MODE_PRIVATE)
        .getString(CLOCK_FORMAT_KEY, null)
    val parsed = stored?.let { runCatching { ClockFormat.valueOf(it) }.getOrNull() } ?: ClockFormat.SYSTEM
    return parsed
}

/** True when the app shows a 24-hour clock, honoring the user setting over the device region default. */
fun uses24HourClock(context: Context): Boolean =
    resolveUses24HourClock(readClockFormat(context), DateFormat.is24HourFormat(context))

/** A time with minutes: "HH:mm" (24-hour) or "h:mm a" (12-hour, for example "9:05 PM"). */
fun clockPattern(uses24: Boolean): String = if (uses24) "HH:mm" else "h:mm a"

/**
 * The label of a full hour: "HH:mm" (24-hour) or "h a" (12-hour, for example "9 PM").
 * [wholeHour] is false for times that are not on the full hour (a place or a device at a :30 or :45 offset): they keep the minutes.
 */
fun hourLabelPattern(uses24: Boolean, wholeHour: Boolean = true): String = if (uses24 || !wholeHour) clockPattern(uses24) else "h a"

/**
 * Malagasy short weekday names from Sunday, for "EEE". Three letters of the full name would give "Ala" four times,
 * and "Zoma" is already short, so it stays in full.
 */
val MG_SHORT_WEEKDAYS = listOf("Alhd", "Alts", "Tal", "Alrb", "Alk", "Zoma", "Sab")

/**
 * A date formatter for [pattern] in [locale]. Use it in place of SimpleDateFormat for patterns with "EEE".
 * In Malagasy, "EEE" shows [MG_SHORT_WEEKDAYS].
 */
fun appDateFormat(pattern: String, locale: Locale): SimpleDateFormat =
    SimpleDateFormat(pattern, locale).apply {
        if (locale.language == "mg") {
            // The array starts with an empty item: Calendar.SUNDAY is 1
            dateFormatSymbols = dateFormatSymbols.apply { shortWeekdays = (listOf("") + MG_SHORT_WEEKDAYS).toTypedArray() }
        }
    }

/**
 * A formatter for [pattern] in [locale], as [appDateFormat]. The AM/PM marker has no dots or spaces ("p. m." becomes "pm"):
 * the digit helper changes dots to decimal commas.
 */
fun clockFormat(pattern: String, locale: Locale): SimpleDateFormat =
    appDateFormat(pattern, locale).apply {
        dateFormatSymbols = dateFormatSymbols.apply { amPmStrings = amPmStrings.map { it.replace(AM_PM_JUNK, "") }.toTypedArray() }
    }

private val AM_PM_JUNK = Regex("[.\\s\\u00A0\\u202F]")
