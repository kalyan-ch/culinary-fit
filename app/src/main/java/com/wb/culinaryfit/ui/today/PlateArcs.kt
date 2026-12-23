package com.wb.culinaryfit.ui.today

/**
 * The plate's fill, in degrees clockwise from 12 o'clock. Within budget the eaten arc is the share
 * of the budget eaten. Over budget the whole circle stands for everything eaten: the eaten arc is
 * the budget's share of it and the over arc the rest, so the over part grows but never wraps.
 * [GAP] degrees are left at both joins, only when over budget.
 */
data class PlateArcs(val eatenSweep: Float, val overStart: Float, val overSweep: Float)

const val GAP = 3f

fun plateArcs(eaten: Int, budget: Int): PlateArcs = when {
    eaten <= 0 -> PlateArcs(0f, 0f, 0f)
    // No budget to fill against: everything eaten is over it.
    budget <= 0 -> PlateArcs(0f, 0f, 360f)
    eaten <= budget -> PlateArcs(360f * eaten / budget, 0f, 0f)
    else -> {
        val within = 360f * budget / eaten
        val over = 360f - within
        PlateArcs((within - GAP).coerceAtLeast(0f), within, (over - GAP).coerceAtLeast(0f))
    }
}

/** A meal's kcal from the day's log, keyed by meal type ("breakfast" … "snack"). */
fun mealTotals(entries: List<Pair<String, Double>>): Map<String, Int> =
    entries.groupBy({ it.first }, { it.second }).mapValues { (_, kcal) -> Math.round(kcal.sum()).toInt() }

/** A bar's fill, 0 to 1; it stops at full once the goal is passed. No goal: empty. */
fun barFraction(value: Double, goal: Int): Float = if (goal <= 0) 0f else (value / goal).toFloat().coerceIn(0f, 1f)
