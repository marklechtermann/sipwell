package com.marklechtermann.sipwell.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.data.Drink
import com.marklechtermann.sipwell.logic.Diary
import com.marklechtermann.sipwell.logic.Mood
import com.marklechtermann.sipwell.logic.Remark
import com.marklechtermann.sipwell.logic.moodFor
import kotlinx.coroutines.delay
import java.time.LocalDate

private val Mood.lines: Int
    get() = when (this) {
        Mood.DRY -> R.array.lines_dry
        Mood.THIRSTY -> R.array.lines_thirsty
        Mood.OK -> R.array.lines_ok
        Mood.HAPPY -> R.array.lines_happy
        Mood.GOAL -> R.array.lines_goal
        Mood.FULL -> R.array.lines_full
    }

private val Remark.lines: Int
    get() = when (this) {
        Remark.BEER -> R.array.lines_beer
        Remark.WINE -> R.array.lines_wine
        Remark.MANY -> R.array.lines_many
        Remark.SUGAR -> R.array.lines_sugar
    }

@Composable
fun HomeScreen(
    diary: Diary,
    today: LocalDate,
    tank: TankState,
    onQuickPick: (Drink, Int) -> Unit,
    /** Takes back the last drink, null when there is nothing to take back. */
    onUndo: (() -> Unit)?,
    onAdd: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val total = diary.total(today)
    val goal = diary.goal(today)
    val progress = diary.progress(today)

    // What the tank shows. A new drink arrives here when it hits the water, half a second after the tap.
    var shown by remember { mutableFloatStateOf(progress) }
    var line by rememberSaveable { mutableIntStateOf(today.dayOfYear) }
    // Axel's remark about the last drink. It stays until he is poked or gets the next drink.
    val remark = diary.remark(today)
    var said by remember { mutableStateOf(remark) }
    val lastDrink = diary.on(today).lastOrNull()?.id
    var tasted by remember { mutableStateOf(lastDrink) }
    // Wine does not change the progress, so the drink itself is a key as well.
    LaunchedEffect(progress, lastDrink) {
        if (tank.falling.isNotEmpty()) delay(450)
        if (tasted != lastDrink) {
            tasted = lastDrink
            said = remark
            line++
        }
        val crossed = shown < 1f && progress >= 1f
        shown = progress
        if (crossed) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(350)
            tank.celebrate()
        }
    }
    val mood = moodFor(shown)
    var headerPx by remember { mutableIntStateOf(0) }
    var dockPx by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().background(p.page)) {
        if (headerPx > 0 && dockPx > 0) with(density) {
            Tank(tank, shown, goal, mood, headerPx.toDp(), dockPx.toDp(), onPoke = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                said = null
                line++
            })
        }

        Column(Modifier.fillMaxWidth().onSizeChanged { headerPx = it.height }.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 10.dp)) {
            Header(diary, today, total, goal, onUndo)
            val lines = stringArrayResource(said?.lines ?: mood.lines)
            Bubble(lines[line % lines.size])
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { dockPx = it.height }
                .navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 14.dp, top = 6.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (pick in diary.quickPicks(today)) {
                    val drink = Drink.byId(pick.drinkId)
                    val name = stringResource(drink.label)
                    val description = stringResource(R.string.ml, formatMl(pick.ml)) + " " + name
                    Squishy(
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickPick(drink, pick.ml)
                        },
                        Modifier.weight(1f).semantics { contentDescription = description },
                    ) {
                        Column(Modifier.padding(top = 10.dp, bottom = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            // The picture grows with the amount, so a small and a big water differ at a glance.
                            Box(Modifier.size(52.dp), Alignment.BottomCenter) {
                                Image(painterResource(drink.image), null, Modifier.size((34 + 18 * (pick.ml / 500f).coerceAtMost(1f)).dp))
                            }
                            Text(stringResource(R.string.ml, formatMl(pick.ml)), Modifier.padding(top = 4.dp), p.ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(R.drawable.ic_chart, R.string.history, onHistory, size = 60.dp)
                ActionButton(stringResource(R.string.add_drink), onAdd, Modifier.weight(1f))
                RoundButton(R.drawable.ic_settings, R.string.settings, onSettings, size = 60.dp)
            }
        }
    }
}

@Composable
private fun Header(diary: Diary, today: LocalDate, total: Int, goal: Int, onUndo: (() -> Unit)?) {
    val p = LocalPalette.current
    val counted by animateIntAsState(total, spring(stiffness = Spring.StiffnessVeryLow), label = "total")
    val streak = diary.streak(today)
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Row(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(formatMl(counted), Modifier.alignByBaseline(), p.ink, style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 76.sp))
                Text(stringResource(R.string.unit_ml), Modifier.alignByBaseline().padding(start = 6.dp), p.ink, style = MaterialTheme.typography.headlineMedium)
            }
            Text(
                if (total >= goal) stringResource(R.string.done, formatMl(goal)) else stringResource(R.string.remaining, formatMl(goal - total)),
                color = p.ink, style = MaterialTheme.typography.titleMedium,
            )
        }
        Column(Modifier.padding(top = 14.dp).height(96.dp), Arrangement.spacedBy(8.dp), Alignment.End) {
            if (streak > 0) Row(
                Modifier.clip(RoundedCornerShape(50)).background(p.card).padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_drop), stringResource(R.string.stat_streak), Modifier.size(18.dp), p.water)
                Text(pluralStringResource(R.plurals.days, streak, streak), color = p.ink, style = MaterialTheme.typography.labelLarge)
            }
            AnimatedVisibility(onUndo != null, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                RoundButton(R.drawable.ic_undo, R.string.undo, { onUndo?.invoke() })
            }
        }
    }
}

/** What Axel has to say. The tail points down to him. */
@Composable
private fun Bubble(text: String) {
    val p = LocalPalette.current
    val tail = with(LocalDensity.current) { 10.dp.toPx() }
    val radius = with(LocalDensity.current) { 22.dp.toPx() }
    val shape = remember(tail, radius) {
        GenericShape { size, _ ->
            val body = size.height - tail
            addRoundRect(RoundRect(0f, 0f, size.width, body, CornerRadius(minOf(radius, body / 2))))
            val x = size.width / 2
            moveTo(x - tail, body - 1f)
            quadraticTo(x - tail * 0.2f, body + tail * 0.4f, x + tail * 0.9f, size.height)
            quadraticTo(x + tail * 0.9f, body + tail * 0.3f, x + tail * 1.1f, body - 1f)
            close()
        }
    }
    Box(Modifier.fillMaxWidth().padding(top = 14.dp), Alignment.Center) {
        AnimatedContent(text, label = "line") { text ->
            Box(Modifier.clip(shape).background(p.card).padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 20.dp).widthIn(max = 300.dp)) {
                Text(text, color = p.ink, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

