package com.marklechtermann.sipwell.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.logic.MAX_GOAL_ML
import com.marklechtermann.sipwell.logic.MIN_GOAL_ML
import com.marklechtermann.sipwell.logic.ReminderPlan
import kotlin.math.roundToInt

private const val GOAL_STEP = 100
private val GOAL_PRESETS = listOf(1500, 2000, 2500, 3000)

@Composable
fun SettingsScreen(
    goal: Int,
    plan: ReminderPlan,
    /** The person said no to notifications, so the switch alone cannot help. */
    blocked: Boolean,
    version: String,
    onGoal: (Int) -> Unit,
    onPlan: (ReminderPlan) -> Unit,
    onSystemSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxSize().background(p.page).verticalScroll(rememberScrollState())
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        Arrangement.spacedBy(14.dp),
    ) {
        PageHeader(R.string.settings, onBack)
        GoalCard(goal, onGoal)
        ReminderCard(plan, blocked, onPlan, onSystemSettings)
        Text(stringResource(R.string.about, version), Modifier.padding(horizontal = 18.dp, vertical = 6.dp), p.inkSoft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun GoalCard(goal: Int, onGoal: (Int) -> Unit) {
    val p = LocalPalette.current
    // While the thumb moves only the number changes; the goal is stored when it is let go.
    var draft by remember(goal) { mutableIntStateOf(goal) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.card).padding(18.dp)) {
        Text(stringResource(R.string.goal_title), color = p.ink, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_minus, R.string.less, { onGoal(goal - GOAL_STEP) }, size = 56.dp, color = p.field, enabled = goal > MIN_GOAL_ML)
            Text(stringResource(R.string.ml, formatMl(draft)), color = p.ink, style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize * 1.15f), maxLines = 1)
            RoundButton(R.drawable.ic_plus, R.string.more, { onGoal(goal + GOAL_STEP) }, size = 56.dp, color = p.field, enabled = goal < MAX_GOAL_ML)
        }
        val name = stringResource(R.string.goal_title)
        Slider(
            value = draft.toFloat(),
            onValueChange = { draft = (it / GOAL_STEP).roundToInt() * GOAL_STEP },
            onValueChangeFinished = { onGoal(draft) },
            valueRange = MIN_GOAL_ML.toFloat()..MAX_GOAL_ML.toFloat(),
            modifier = Modifier.semantics { contentDescription = name },
            colors = SliderDefaults.colors(thumbColor = p.action, activeTrackColor = p.water, inactiveTrackColor = p.field),
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
            for (preset in GOAL_PRESETS) {
                val selected = preset == draft
                Squishy({ onGoal(preset) }, Modifier.weight(1f), RoundedCornerShape(18.dp), if (selected) p.water else p.field) {
                    Text(
                        formatMl(preset), Modifier.padding(vertical = 13.dp),
                        if (!selected) p.ink else if (p.dark) p.page else Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                    )
                }
            }
        }
        Text(stringResource(R.string.goal_hint), Modifier.padding(top = 14.dp), p.ink, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.goal_future), Modifier.padding(top = 4.dp), p.inkSoft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReminderCard(plan: ReminderPlan, blocked: Boolean, onPlan: (ReminderPlan) -> Unit, onSystemSettings: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.card).padding(18.dp)) {
        Row(
            Modifier.toggleable(plan.enabled, role = Role.Switch) { onPlan(plan.copy(enabled = it)) },
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.axel_thirsty), null, Modifier.size(76.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.reminder_title), color = p.ink, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.reminder_hint), color = p.inkSoft, style = MaterialTheme.typography.bodyMedium)
            }
            Switch(
                plan.enabled, null,
                colors = SwitchDefaults.colors(checkedTrackColor = p.water, checkedThumbColor = Color.White, uncheckedTrackColor = p.field, uncheckedThumbColor = p.inkSoft, uncheckedBorderColor = p.inkSoft),
            )
        }
        if (blocked) {
            Text(stringResource(R.string.reminder_denied), Modifier.padding(top = 12.dp), p.ink, style = MaterialTheme.typography.bodyMedium)
            TextButton(onSystemSettings) { Text(stringResource(R.string.open_settings), color = p.action, style = MaterialTheme.typography.labelLarge) }
        }
        AnimatedVisibility(plan.enabled) {
            Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
                Stepper(stringResource(R.string.reminder_from), stringResource(R.string.hour, plan.fromHour), plan.fromHour > 5, plan.fromHour < plan.toHour - 1) { onPlan(plan.copy(fromHour = plan.fromHour + it)) }
                Stepper(stringResource(R.string.reminder_to), stringResource(R.string.hour, plan.toHour), plan.toHour > plan.fromHour + 1, plan.toHour < 23) { onPlan(plan.copy(toHour = plan.toHour + it)) }
                Stepper(stringResource(R.string.reminder_every), stringResource(R.string.hours_short, plan.everyHours), plan.everyHours > 1, plan.everyHours < 4) { onPlan(plan.copy(everyHours = plan.everyHours + it)) }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, canLess: Boolean, canMore: Boolean, onStep: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), p.ink, style = MaterialTheme.typography.titleMedium)
        RoundButton(R.drawable.ic_minus, R.string.less, { onStep(-1) }, color = p.field, enabled = canLess)
        Text(value, Modifier.width(74.dp), p.ink, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 1)
        RoundButton(R.drawable.ic_plus, R.string.more, { onStep(1) }, color = p.field, enabled = canMore)
    }
}
