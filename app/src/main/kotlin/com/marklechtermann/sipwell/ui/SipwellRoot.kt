package com.marklechtermann.sipwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.data.Drink
import com.marklechtermann.sipwell.logic.Diary
import com.marklechtermann.sipwell.logic.Entry
import com.marklechtermann.sipwell.logic.ReminderPlan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val UNDO_MS = 6_000L

enum class Page { HOME, HISTORY, SETTINGS }

/** What the screens can do. The activity connects it to the stores. */
class Actions(
    val add: (Drink, Int, LocalDate) -> Entry,
    val delete: (Entry) -> Unit,
    /** Puts a deleted drink back with its old time. */
    val restore: (Entry) -> Unit,
    val setGoal: (Int) -> Unit,
    val setPlan: (ReminderPlan) -> Unit,
    val openSystemSettings: () -> Unit,
)

@Composable
fun SipwellRoot(diary: Diary, today: LocalDate, plan: ReminderPlan, blocked: Boolean, version: String, actions: Actions) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    // The day a drink is being added to, null while the sheet is closed.
    var adding by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    // The last drink from the home screen. For a few seconds it can be taken back.
    var last by remember { mutableStateOf<Entry?>(null) }
    val tank = remember { TankState() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    fun offerUndo(text: Int, entry: Entry, undo: () -> Unit) {
        val name = resources.getString(Drink.byId(entry.drinkId).label)
        scope.launch {
            // Only the newest message counts, otherwise quick taps would queue up.
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(resources.getString(text, formatMl(entry.ml), name), resources.getString(R.string.undo), duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo()
        }
    }

    fun pour(drink: Drink, ml: Int, day: LocalDate) {
        val entry = actions.add(drink, ml, day)
        if (page == Page.HOME) {
            // No message here: the falling drink says it all, and a bar would cover Axel.
            tank.pour(drink, ml)
            last = entry
        } else {
            offerUndo(R.string.logged, entry) { actions.delete(entry) }
        }
    }

    LaunchedEffect(last) {
        if (last != null) delay(UNDO_MS)
        last = null
    }
    BackHandler(page != Page.HOME) { page = Page.HOME }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            page,
            transitionSpec = {
                if (targetState == Page.HOME) fadeIn() togetherWith slideOutVertically { it } + fadeOut()
                else slideInVertically { it } + fadeIn() togetherWith fadeOut()
            },
            label = "page",
        ) { current ->
            when (current) {
                Page.HOME -> HomeScreen(
                    diary, today, tank,
                    onQuickPick = { drink, ml -> pour(drink, ml, today) },
                    onUndo = last?.let { entry -> { actions.delete(entry); last = null } },
                    onAdd = { adding = today },
                    onHistory = { page = Page.HISTORY },
                    onSettings = { page = Page.SETTINGS },
                )
                Page.HISTORY -> HistoryScreen(
                    diary, today,
                    onBack = { page = Page.HOME },
                    onAdd = { adding = it },
                    onDelete = { entry ->
                        actions.delete(entry)
                        offerUndo(R.string.deleted, entry) { actions.restore(entry) }
                    },
                )
                Page.SETTINGS -> SettingsScreen(
                    diary.goal(today), plan, blocked, version, actions.setGoal, actions.setPlan, actions.openSystemSettings,
                    onBack = { page = Page.HOME },
                )
            }
        }
        if (page == Page.HISTORY) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp)) {
            Snackbar(it, shape = RoundedCornerShape(24.dp))
        }
    }

    adding?.let { day -> DrinkSheet({ adding = null }) { drink, ml -> pour(drink, ml, day) } }
}
