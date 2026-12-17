package io.github.b00tzilla.macros

import java.util.Locale
import kotlin.math.roundToLong

/** Whole number with thousands separators, e.g. 1,640. */
fun Double.whole(): String = String.format(Locale.US, "%,d", roundToLong())

/** Up to one decimal, without a trailing ".0", e.g. 12.5 or 12. */
fun Double.short(): String {
    val tenths = (this * 10).roundToLong()
    return if (tenths % 10 == 0L) (tenths / 10).toString()
    else String.format(Locale.US, "%.1f", tenths / 10.0)
}

/** Parses what the user typed: accepts "12", "12.5" and "12,5". */
fun String.toAmountOrNull(): Double? =
    trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }

fun Macros.summary(): String =
    "${kcal.whole()} kcal · P ${protein.short()} · C ${carbs.short()} · F ${fat.short()}"
