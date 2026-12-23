package com.wb.culinaryfit.ui.today

import org.junit.Assert.assertEquals
import org.junit.Test

class PlateArcsTest {

    private fun assertArcs(expected: PlateArcs, actual: PlateArcs) {
        assertEquals(expected.eatenSweep, actual.eatenSweep, 0.01f)
        assertEquals(expected.overStart, actual.overStart, 0.01f)
        assertEquals(expected.overSweep, actual.overSweep, 0.01f)
    }

    @Test
    fun nothingLogged() = assertArcs(PlateArcs(0f, 0f, 0f), plateArcs(0, 2641))

    @Test
    fun withinBudgetIsTheShareEaten() = assertArcs(PlateArcs(90f, 0f, 0f), plateArcs(660, 2640))

    @Test
    fun exactlyOnBudgetIsAFullCircleWithNoGap() = assertArcs(PlateArcs(360f, 0f, 0f), plateArcs(2640, 2640))

    @Test
    fun slightlyOverSplitsTheCircleWithGaps() {
        // 3000 eaten of 2400: within = 288°, over = 72°, less 3° at each join.
        assertArcs(PlateArcs(285f, 288f, 69f), plateArcs(3000, 2400))
    }

    @Test
    fun moreThanTwiceTheBudgetGrowsTheOverPartWithoutWrapping() {
        // 6000 of 2000: within = 120°, over = 240°.
        val arcs = plateArcs(6000, 2000)
        assertArcs(PlateArcs(117f, 120f, 237f), arcs)
        assertEquals(360f, arcs.overStart + arcs.overSweep + GAP, 0.01f)
    }

    @Test
    fun earningMoreMovesAnOverDayBackUnder() {
        assertEquals(true, plateArcs(2600, 2500).overSweep > 0f)
        assertArcs(PlateArcs(360f * 2600 / 2700, 0f, 0f), plateArcs(2600, 2700))
    }

    @Test
    fun zeroOrNegativeBudgetIsAllOver() {
        assertArcs(PlateArcs(0f, 0f, 360f), plateArcs(500, 0))
        assertArcs(PlateArcs(0f, 0f, 360f), plateArcs(500, -10))
    }

    @Test
    fun mealTotalsSumEachMeal() {
        val totals = mealTotals(listOf("breakfast" to 300.4, "lunch" to 640.0, "breakfast" to 120.0))
        assertEquals(mapOf("breakfast" to 420, "lunch" to 640), totals)
    }

    @Test
    fun barsStopAtFullAndAreEmptyWithoutAGoal() {
        assertEquals(0.5f, barFraction(17.5, 35), 0.001f)
        assertEquals(1f, barFraction(50.0, 35), 0.001f)
        assertEquals(0f, barFraction(14.0, 0), 0.001f)
    }
}
