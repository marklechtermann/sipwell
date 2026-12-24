package com.marklechtermann.sipwell

import com.marklechtermann.sipwell.data.Drink
import com.marklechtermann.sipwell.logic.DEFAULT_GOAL_ML
import com.marklechtermann.sipwell.logic.Diary
import com.marklechtermann.sipwell.logic.Entry
import com.marklechtermann.sipwell.logic.Mood
import com.marklechtermann.sipwell.logic.QuickPick
import com.marklechtermann.sipwell.logic.ReminderPlan
import com.marklechtermann.sipwell.logic.moodFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class HydrationTest {
    private val today = LocalDate.of(2026, 12, 24)
    private var id = 0L

    private fun drank(daysAgo: Long, ml: Int, drink: String = "water") = Entry(id++, drink, ml, id, today.minusDays(daysAgo))

    @Test
    fun `a new goal leaves the days before it alone`() {
        val diary = Diary(goals = mapOf(today.minusDays(5) to 1500, today to 3000))
        assertEquals(3000, diary.goal(today))
        assertEquals(1500, diary.goal(today.minusDays(1)))
        assertEquals(1500, diary.goal(today.minusDays(30)))
        assertEquals(DEFAULT_GOAL_ML, Diary().goal(today))
    }

    @Test
    fun `an unfinished today does not break the streak`() {
        val before = listOf(drank(1, 2000), drank(2, 1000), drank(2, 1000), drank(4, 5000))
        assertEquals(2, Diary(before).streak(today))
        assertEquals(3, Diary(before + drank(0, 2000)).streak(today))
        assertEquals(0, Diary(listOf(drank(2, 2000))).streak(today))
    }

    @Test
    fun `average skips days without an entry and mix sorts by amount`() {
        val diary = Diary(listOf(drank(0, 1000), drank(3, 2000, "tea"), drank(3, 500), drank(40, 9000, "cola")))
        assertEquals(1750, diary.average(today, 7))
        assertEquals(0, Diary().average(today, 7))
        assertEquals(listOf("tea" to 2000, "water" to 1500), diary.mix(today, 30))
    }

    @Test
    fun `quick picks follow habits and do not move during the day`() {
        val habits = List(3) { drank(1, 330, "cola") } + List(2) { drank(2, 40, "coffee") } + drank(1, 777)
        val picks = Diary(habits).quickPicks(today)
        assertEquals(listOf(QuickPick("cola", 330), QuickPick("coffee", 40), QuickPick("water", 250), QuickPick("water", 500)), picks)
        assertEquals(picks, Diary(habits + List(9) { drank(0, 500, "tea") }).quickPicks(today))
    }

    @Test
    fun `moods change at their limits`() {
        assertEquals(
            listOf(Mood.DRY, Mood.THIRSTY, Mood.OK, Mood.HAPPY, Mood.GOAL, Mood.FULL),
            listOf(0f, 0.05f, 0.35f, 0.7f, 1f, 1.6f).map(::moodFor),
        )
    }

    @Test
    fun `reminders stay inside their hours`() {
        val plan = ReminderPlan(enabled = true, fromHour = 9, toHour = 20, everyHours = 3)
        fun next(hour: Int, minute: Int) = plan.next(LocalDateTime.of(today, LocalTime.of(hour, minute)))
        assertEquals(today.atTime(9, 0), next(3, 0))
        assertEquals(today.atTime(12, 0), next(9, 0))
        assertEquals(today.atTime(18, 0), next(15, 1))
        assertEquals(today.plusDays(1).atTime(9, 0), next(18, 30))
    }

    @Test
    fun `axel only nags when the day is behind`() {
        val plan = ReminderPlan(fromHour = 8, toHour = 20)
        assertTrue(plan.isBehind(LocalTime.of(8, 0), 0, 2000))
        assertTrue(plan.isBehind(LocalTime.of(14, 0), 900, 2000))
        assertFalse(plan.isBehind(LocalTime.of(14, 0), 1000, 2000))
        assertFalse(plan.isBehind(LocalTime.of(23, 0), 2000, 2000))
    }

    @Test
    fun `drink ids are unique and every drink has sizes`() {
        assertEquals(Drink.entries.size, Drink.entries.map { it.id }.toSet().size)
        assertTrue(Drink.entries.all { it.servings.isNotEmpty() })
    }
}
