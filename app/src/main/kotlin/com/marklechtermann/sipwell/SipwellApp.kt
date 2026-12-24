package com.marklechtermann.sipwell

import android.app.Application
import com.marklechtermann.sipwell.data.DiaryStore
import com.marklechtermann.sipwell.data.ReminderSettings
import com.marklechtermann.sipwell.reminder.Reminders

/** Holds the two stores, so the screen and the notification button write to the same place. */
class SipwellApp : Application() {
    val diary by lazy { DiaryStore(this) }
    val reminderSettings by lazy { ReminderSettings(this) }

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
        // Also repairs the alarm after a force stop, which removes all alarms of an app.
        Reminders.schedule(this, reminderSettings.plan.value)
    }
}
