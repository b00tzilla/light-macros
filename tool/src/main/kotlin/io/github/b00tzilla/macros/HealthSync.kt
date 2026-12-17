package io.github.b00tzilla.macros

import java.net.URLEncoder
import java.util.Locale

/**
 * Hands logged food to Apple Health through an iPhone Shortcut.
 *
 * The Light Phone shows a QR code holding a `shortcuts://` link. Scanning it with the iPhone
 * camera runs the "Light Macros" Shortcut with a short text payload, and the Shortcut logs one
 * Health sample per day and nutrient. Only entries that have never been synced are included, so
 * every sync is additive and a day is never counted twice.
 *
 * Payload format (version 1):
 *   LM1;2026-12-16,1820,140.5,190,60.2;2026-12-17,640,52,40,21
 * i.e. "LM1", then one "date,kcal,protein,carbs,fat" group per day, separated by ";".
 */
object HealthSync {
    const val SHORTCUT_NAME = "Light Macros"
    const val PAYLOAD_VERSION = "LM1"

    data class Day(val date: String, val macros: Macros, val entryIds: List<Long>)

    fun groupByDay(entries: List<FoodEntry>): List<Day> =
        entries.groupBy { it.day }
            .toSortedMap()
            .map { (date, dayEntries) ->
                Day(
                    date = date,
                    macros = dayEntries.fold(Macros()) { total, entry -> total + entry.macros },
                    entryIds = dayEntries.map { it.id },
                )
            }

    fun payload(days: List<Day>): String =
        (listOf(PAYLOAD_VERSION) + days.map { day ->
            listOf(
                day.date,
                day.macros.kcal.number(),
                day.macros.protein.number(),
                day.macros.carbs.number(),
                day.macros.fat.number(),
            ).joinToString(",")
        }).joinToString(";")

    fun shortcutUrl(payload: String): String =
        "shortcuts://run-shortcut?name=${encode(SHORTCUT_NAME)}&input=text&text=${encode(payload)}"

    private fun Double.number(): String = String.format(Locale.US, "%.1f", this).removeSuffix(".0")

    // URLEncoder does form encoding; Shortcuts wants %20 rather than + for spaces.
    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")
}
