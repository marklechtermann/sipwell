package com.marklechtermann.sipwell.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.marklechtermann.sipwell.MainActivity
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.SipwellApp
import com.marklechtermann.sipwell.logic.ReminderPlan
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

private const val CHANNEL = "thirst"
private const val NOTIFICATION_ID = 1
private const val ACTION_REMIND = "com.marklechtermann.sipwell.REMIND"
private const val ACTION_DRINK = "com.marklechtermann.sipwell.DRINK"
private const val QUICK_ML = 250

object Reminders {
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** One inexact alarm for the next slot. The receiver plans the one after it, so no exact-alarm permission is needed. */
    fun schedule(context: Context, plan: ReminderPlan) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = broadcast(context, ACTION_REMIND)
        alarms.cancel(pending)
        if (plan.enabled) {
            val at = plan.next(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    fun canNotify(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun dismiss(context: Context) = NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)

    internal fun notifyIfBehind(app: SipwellApp) {
        val diary = app.diary.diary.value
        val today = LocalDate.now()
        val total = diary.total(today)
        val goal = diary.goal(today)
        if (!canNotify(app) || !app.reminderSettings.plan.value.isBehind(LocalTime.now(), total, goal)) return

        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val image = if (total == 0) R.drawable.axel_dry else R.drawable.axel_thirsty
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        val notification = NotificationCompat.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_drop)
            .setColor(ContextCompat.getColor(app, R.color.brand))
            .setLargeIcon(BitmapFactory.decodeResource(app.resources, image, options))
            .setContentTitle(app.resources.getStringArray(R.array.reminder_titles).random())
            .setContentText(app.getString(R.string.reminder_text, total, goal))
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_drop, app.getString(R.string.reminder_action, QUICK_ML), broadcast(app, ACTION_DRINK))
            .build()
        try {
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // The permission was taken away between the check and the call: no reminder then.
        }
    }

    private fun broadcast(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, action.hashCode(), Intent(context, ReminderReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/** Gets the alarm, the button in the notification, and the end of a restart or an app update (which remove alarms). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SipwellApp
        when (intent.action) {
            ACTION_REMIND -> Reminders.notifyIfBehind(app)
            ACTION_DRINK -> {
                app.diary.add("water", QUICK_ML, LocalDate.now())
                Reminders.dismiss(app)
                return
            }
        }
        Reminders.schedule(app, app.reminderSettings.plan.value)
    }
}
