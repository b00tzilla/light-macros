package io.github.b00tzilla.macros

import kotlin.test.Test
import kotlin.test.assertEquals

class HealthSyncTest {
    private fun entry(id: Long, day: String, kcal: Double, p: Double, c: Double, f: Double) =
        FoodEntry(id = id, day = day, name = "food $id", kcal = kcal, protein = p, carbs = c, fat = f)

    @Test
    fun groupsByDayInDateOrder() {
        val days = HealthSync.groupByDay(
            listOf(
                entry(3, "2026-12-17", 200.0, 10.0, 20.0, 5.0),
                entry(1, "2026-12-16", 500.0, 40.0, 50.0, 12.25),
                entry(2, "2026-12-17", 300.0, 20.0, 30.0, 10.0),
            )
        )
        assertEquals(listOf("2026-12-16", "2026-12-17"), days.map { it.date })
        assertEquals(Macros(500.0, 30.0, 50.0, 15.0), days[1].macros)
        assertEquals(listOf(3L, 2L), days[1].entryIds)
    }

    @Test
    fun payloadIsCompact() {
        val days = HealthSync.groupByDay(
            listOf(
                entry(1, "2026-12-16", 1820.0, 140.5, 190.0, 60.24),
                entry(2, "2026-12-17", 640.0, 52.0, 40.0, 21.0),
            )
        )
        assertEquals(
            "LM1;2026-12-16,1820,140.5,190,60.2;2026-12-17,640,52,40,21",
            HealthSync.payload(days),
        )
    }

    @Test
    fun shortcutUrlEncodesSpacesAsPercent20() {
        assertEquals(
            "shortcuts://run-shortcut?name=Light%20Macros&input=text&text=LM1%3B2026-12-17%2C640%2C52%2C40%2C21",
            HealthSync.shortcutUrl("LM1;2026-12-17,640,52,40,21"),
        )
    }

    @Test
    fun parsesAmounts() {
        assertEquals(12.5, "12,5".toAmountOrNull())
        assertEquals(null, "-3".toAmountOrNull())
        assertEquals("1,640", 1640.4.whole())
        assertEquals("12", 12.04.short())
        assertEquals("12.5", 12.5.short())
    }
}
