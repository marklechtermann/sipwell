package com.marklechtermann.sipwell

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.marklechtermann.sipwell.logic.ReminderPlan
import com.marklechtermann.sipwell.reminder.Reminders
import com.marklechtermann.sipwell.ui.Actions
import com.marklechtermann.sipwell.ui.SipwellRoot
import com.marklechtermann.sipwell.ui.SipwellTheme
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SipwellApp
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

        setContent {
            val diary by app.diary.diary.collectAsStateWithLifecycle()
            val plan by app.reminderSettings.plan.collectAsStateWithLifecycle()
            // A new day starts while the app is open at midnight, or when it comes back the next morning.
            val today by produceState(LocalDate.now()) {
                lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    while (true) {
                        value = LocalDate.now()
                        delay(Duration.between(LocalDateTime.now(), value.plusDays(1).atStartOfDay()).toMillis().coerceIn(1_000, 60_000))
                    }
                }
            }
            var canNotify by remember { mutableStateOf(Reminders.canNotify(this)) }
            LifecycleResumeEffect(Unit) {
                canNotify = Reminders.canNotify(this@MainActivity)
                Reminders.dismiss(this@MainActivity)
                onPauseOrDispose { }
            }
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canNotify = it }

            fun save(new: ReminderPlan) {
                app.reminderSettings.save(new)
                Reminders.schedule(app, new)
                if (new.enabled && !plan.enabled && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            SipwellTheme {
                SipwellRoot(
                    diary, today, plan, blocked = plan.enabled && !canNotify, version,
                    Actions(
                        add = { drink, ml, day -> app.diary.add(drink.id, ml, day) },
                        delete = { app.diary.delete(it.id) },
                        restore = { app.diary.add(it.drinkId, it.ml, it.day, it.at) },
                        setGoal = { app.diary.setGoal(LocalDate.now(), it) },
                        setPlan = ::save,
                        openSystemSettings = {
                            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                        },
                    ),
                )
            }
        }
    }
}
