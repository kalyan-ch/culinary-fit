package com.wb.culinaryfit.ui.weight

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MovingAverageTest {

    private val d = LocalDate.of(2026, 12, 1)

    @Test
    fun averagesTheSevenDaysEndingOnEachWeighIn() {
        val points = movingAverage(listOf(d to 80.0, d.plusDays(3) to 79.0, d.plusDays(7) to 78.0))
        assertEquals(80.0, points[0].avg, 1e-9)
        assertEquals(79.5, points[1].avg, 1e-9)
        // Day 7's window is days 1–7, so day 0 has dropped out.
        assertEquals(78.5, points[2].avg, 1e-9)
    }

    @Test
    fun gapsShrinkTheWindowInsteadOfInventingValues() {
        val points = movingAverage(listOf(d to 80.0, d.plusDays(20) to 76.0))
        assertEquals(76.0, points[1].avg, 1e-9)
    }
}
