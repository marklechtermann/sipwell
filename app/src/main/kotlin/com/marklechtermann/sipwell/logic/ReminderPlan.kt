package com.marklechtermann.sipwell.logic

import java.time.LocalDateTime
import java.time.LocalTime

/** Reminders between [fromHour] and [toHour] (both included), every [everyHours] hours. */
data class ReminderPlan(
    val enabled: Boolean = false,
    val fromHour: Int = 9,
    val toHour: Int = 21,
    val everyHours: Int = 2,
) {
    private val slots: List<Int> get() = (fromHour..toHour step everyHours).toList()

    /** The first slot after [now], today or tomorrow. */
    fun next(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate()
        return slots.map { today.atTime(it, 0) }.firstOrNull { it > now }
            ?: today.plusDays(1).atTime(fromHour, 0)
    }

    /**
     * True when less was drunk than the time of day asks for. The goal is spread evenly between the first and the last
     * reminder, so nobody is nagged who is on track.
     */
    fun isBehind(now: LocalTime, total: Int, goal: Int): Boolean {
        val span = (toHour - fromHour).coerceAtLeast(1) * 60f
        val elapsed = (now.hour - fromHour) * 60f + now.minute
        val share = (elapsed / span).coerceIn(0f, 1f)
        // At the first reminder nothing is due yet, but a day that has not started deserves a nudge.
        return total < goal && (total == 0 || total < goal * share)
    }
}
