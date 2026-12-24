package com.marklechtermann.sipwell.data

import android.content.Context
import androidx.core.content.edit
import com.marklechtermann.sipwell.logic.ReminderPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ReminderSettings(context: Context) {
    private val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        ReminderPlan().let {
            ReminderPlan(
                enabled = prefs.getBoolean("enabled", it.enabled),
                fromHour = prefs.getInt("from", it.fromHour),
                toHour = prefs.getInt("to", it.toHour),
                everyHours = prefs.getInt("every", it.everyHours),
            )
        },
    )
    val plan: StateFlow<ReminderPlan> = state.asStateFlow()

    fun save(plan: ReminderPlan) {
        prefs.edit {
            putBoolean("enabled", plan.enabled)
            putInt("from", plan.fromHour)
            putInt("to", plan.toHour)
            putInt("every", plan.everyHours)
        }
        state.value = plan
    }
}
