package com.marklechtermann.sipwell.logic

import java.time.LocalDate

const val DEFAULT_GOAL_ML = 2000
const val MIN_GOAL_ML = 500
const val MAX_GOAL_ML = 5000

/** One logged drink. [day] is the local date it counts for, [at] the epoch milliseconds of the entry. */
data class Entry(val id: Long, val drinkId: String, val ml: Int, val at: Long, val day: LocalDate)

/** A drink and an amount that can be logged with one tap. */
data class QuickPick(val drinkId: String, val ml: Int)

/** How Axel feels, from bone dry to overfilled. */
enum class Mood { DRY, THIRSTY, OK, HAPPY, GOAL, FULL }

fun moodFor(progress: Float): Mood = when {
    progress < 0.05f -> Mood.DRY
    progress < 0.35f -> Mood.THIRSTY
    progress < 0.7f -> Mood.OK
    progress < 1f -> Mood.HAPPY
    progress < 1.6f -> Mood.GOAL
    else -> Mood.FULL
}

/** Everything that was logged, with the goals that were valid at the time. */
data class Diary(
    val entries: List<Entry> = emptyList(),
    /** The goal from this day on. A changed goal must not rewrite the days before it. */
    val goals: Map<LocalDate, Int> = emptyMap(),
) {
    private val byDay: Map<LocalDate, List<Entry>> = entries.groupBy { it.day }

    fun on(day: LocalDate): List<Entry> = byDay[day].orEmpty()

    fun total(day: LocalDate): Int = on(day).sumOf { it.ml }

    fun goal(day: LocalDate): Int =
        goals.filterKeys { it <= day }.maxByOrNull { it.key }?.value
            // Days before the first goal use that first goal instead of a default nobody chose.
            ?: goals.minByOrNull { it.key }?.value
            ?: DEFAULT_GOAL_ML

    fun progress(day: LocalDate): Float = total(day).toFloat() / goal(day)

    fun reached(day: LocalDate): Boolean = total(day) >= goal(day)

    /** Days in a row with the goal reached. Today counts once it is done, but does not break the streak before that. */
    fun streak(today: LocalDate): Int {
        var day = if (reached(today)) today else today.minusDays(1)
        var count = 0
        while (reached(day)) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    /** Average per day over the days with at least one entry among the last [days] days. */
    fun average(today: LocalDate, days: Int): Int {
        val totals = (0 until days).map { total(today.minusDays(it.toLong())) }.filter { it > 0 }
        return if (totals.isEmpty()) 0 else totals.sum() / totals.size
    }

    /** Millilitres per drink over the last [days] days, the largest first. */
    fun mix(today: LocalDate, days: Int): List<Pair<String, Int>> {
        val from = today.minusDays(days - 1L)
        return entries.filter { it.day in from..today }
            .groupBy { it.drinkId }
            .map { (drink, list) -> drink to list.sumOf { it.ml } }
            .sortedByDescending { it.second }
    }

    /**
     * The shortcuts on the home screen: what was logged most often in the two weeks before [today], filled up with
     * defaults. Today is left out on purpose, so the buttons never move while they are being used.
     */
    fun quickPicks(today: LocalDate, count: Int = 4): List<QuickPick> {
        val from = today.minusDays(14)
        val habits = entries.filter { it.day >= from && it.day < today }
            .groupingBy { QuickPick(it.drinkId, it.ml) }
            .eachCount()
            .filterValues { it >= 2 }
            .entries.sortedByDescending { it.value }
            .map { it.key }
        return (habits + DEFAULT_PICKS).distinct().take(count)
    }

    private companion object {
        val DEFAULT_PICKS = listOf(
            QuickPick("water", 250), QuickPick("water", 500), QuickPick("tea", 300), QuickPick("coffee", 150),
        )
    }
}
