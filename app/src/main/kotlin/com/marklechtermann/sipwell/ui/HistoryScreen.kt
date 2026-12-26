package com.marklechtermann.sipwell.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.data.Drink
import com.marklechtermann.sipwell.logic.BETTER_CUBES
import com.marklechtermann.sipwell.logic.Diary
import com.marklechtermann.sipwell.logic.Entry
import com.marklechtermann.sipwell.logic.Intake
import com.marklechtermann.sipwell.logic.MAX_CUBES
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HistoryScreen(diary: Diary, today: LocalDate, onBack: () -> Unit, onAdd: (LocalDate) -> Unit, onDelete: (Entry) -> Unit) {
    val p = LocalPalette.current
    var day by rememberSaveable { mutableStateOf(today) }
    Column(
        Modifier.fillMaxSize().background(p.page).verticalScroll(rememberScrollState())
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        Arrangement.spacedBy(14.dp),
    ) {
        PageHeader(R.string.history, onBack)
        Week(diary, today, day) { day = it }
        DayCard(diary, day, today, onAdd, onDelete)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val streak = diary.streak(today)
            Stat(pluralStringResource(R.plurals.days, streak, streak), stringResource(R.string.stat_streak), Modifier.weight(1f))
            Stat(stringResource(R.string.ml, formatMl(diary.average(today, 7))), stringResource(R.string.stat_average), Modifier.weight(1f))
        }
        Mix(diary.mix(today, 30))
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(LocalPalette.current.card).padding(18.dp)) { content() }
}

/** Seven test tubes, filled as far as the day was. */
@Composable
private fun Week(diary: Diary, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val p = LocalPalette.current
    val locale = LocalConfiguration.current.locales[0]
    val first = selected.with(TemporalAdjusters.previousOrSame(WeekFields.of(locale).firstDayOfWeek))
    val short = DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
    Card {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_back, R.string.previous_week, { onSelect(selected.minusWeeks(1)) }, color = p.field)
            Text("${first.format(short)} – ${first.plusDays(6).format(short)}", color = p.ink, style = MaterialTheme.typography.titleMedium)
            RoundButton(R.drawable.ic_forward, R.string.next_week, { onSelect(minOf(selected.plusWeeks(1), today)) }, color = p.field, enabled = first.plusWeeks(1) <= today)
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
            for (i in 0L..6L) {
                val day = first.plusDays(i)
                val isSelected = day == selected
                val description = day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)) + ", " +
                    stringResource(R.string.day_total, formatMl(diary.total(day)), formatMl(diary.goal(day)))
                Squishy(
                    { onSelect(day) },
                    Modifier.weight(1f).semantics {
                        contentDescription = description
                        this.selected = isSelected
                    },
                    RoundedCornerShape(18.dp), if (isSelected) p.field else p.card, enabled = day <= today,
                ) {
                    Column(Modifier.padding(vertical = 8.dp).clearAndSetSemantics { }, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                        Tube(if (day <= today) diary.progress(day) else 0f)
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, locale).trimEnd('.'),
                            color = if (day == today) p.action else p.ink, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Tube(progress: Float) {
    val p = LocalPalette.current
    val level by animateFloatAsState(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.6f, stiffness = 120f), label = "tube")
    Canvas(Modifier.size(width = 30.dp, height = 132.dp)) {
        val r = CornerRadius(size.width / 2)
        val glass = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), r)) }
        drawPath(glass, if (p.dark) Color(0xFF14164A) else Color(0xFFF6DDBD))
        clipPath(glass) {
            if (level > 0f) {
                val y = size.height * (1 - level * 0.94f)
                val water = Path().apply {
                    moveTo(0f, y)
                    for (i in 0..12) lineTo(size.width * i / 12, y + sin(i / 12f * 2 * PI.toFloat()) * 2.5.dp.toPx())
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(water, Brush.verticalGradient(listOf(p.waterTop, p.waterDeep), y, size.height))
                if (level > 0.25f) drawCircle(p.foam.copy(alpha = 0.6f), 2.5.dp.toPx(), Offset(size.width * 0.62f, y + 18.dp.toPx()))
                if (level > 0.4f) drawCircle(p.foam.copy(alpha = 0.45f), 1.8.dp.toPx(), Offset(size.width * 0.68f, y + 32.dp.toPx()))
            }
            drawRoundRect(Color.White.copy(alpha = if (p.dark) 0.10f else 0.45f), Offset(size.width * 0.2f, 14.dp.toPx()), Size(4.dp.toPx(), size.height * 0.42f), CornerRadius(4.dp.toPx()))
        }
    }
}

@Composable
private fun DayCard(diary: Diary, day: LocalDate, today: LocalDate, onAdd: (LocalDate) -> Unit, onDelete: (Entry) -> Unit) {
    val p = LocalPalette.current
    val locale = LocalConfiguration.current.locales[0]
    val title = when (day) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> day.format(DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale))
    }
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    val entries = diary.on(day)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = p.ink, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.day_total, formatMl(diary.total(day)), formatMl(diary.goal(day))), color = p.inkSoft, style = MaterialTheme.typography.bodyLarge)
                if (entries.isNotEmpty()) Text(intakeText(diary.intake(day)), color = p.inkSoft, style = MaterialTheme.typography.bodyLarge)
            }
            RoundButton(R.drawable.ic_plus, if (day == today) R.string.add_drink else R.string.add_to_day, { onAdd(day) }, size = 52.dp, color = p.action, tint = p.onAction)
        }
        if (diary.intake(day).cubes > 0) Text(
            stringResource(R.string.sugar_hint, MAX_CUBES, BETTER_CUBES),
            Modifier.padding(top = 6.dp), p.inkSoft, style = MaterialTheme.typography.bodyMedium,
        )
        if (entries.isEmpty()) Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Image(painterResource(R.drawable.axel_dry), null, Modifier.size(96.dp))
            Text(stringResource(if (day == today) R.string.empty_day else R.string.empty_past_day), color = p.ink, style = MaterialTheme.typography.bodyLarge)
        }
        for (entry in entries.asReversed()) {
            val drink = entry.drink
            val name = stringResource(drink.label)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Image(painterResource(drink.image), null, Modifier.size(44.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = p.ink, style = MaterialTheme.typography.titleMedium)
                    val at = Instant.ofEpochMilli(entry.at).atZone(ZoneId.systemDefault())
                    // A drink that was added to an earlier day later on has no meaningful time.
                    val kcal = drink.intake(entry.ml).roundKcal
                    val details = listOfNotNull(
                        at.format(time).takeIf { at.toLocalDate() == entry.day },
                        if (kcal > 0) stringResource(R.string.kcal_exact, formatMl(kcal)) else null,
                    )
                    if (details.isNotEmpty()) Text(details.joinToString(" · "), color = p.inkSoft, style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.ml, formatMl(entry.ml)), color = p.ink, style = MaterialTheme.typography.titleMedium)
                    if (entry.countedMl < entry.ml) Text(
                        stringResource(R.string.counted, formatMl(entry.countedMl)),
                        color = p.inkSoft, style = MaterialTheme.typography.bodyMedium,
                    )
                }
                val remove = stringResource(R.string.delete_entry, name)
                Squishy({ onDelete(entry) }, Modifier.size(44.dp).semantics { contentDescription = remove }, CircleShape, p.card) {
                    Icon(painterResource(R.drawable.ic_close), null, Modifier.size(20.dp), p.inkSoft)
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    val p = LocalPalette.current
    Card(modifier) {
        Text(value, color = p.ink, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
        Text(label, color = p.inkSoft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Mix(mix: List<Pair<String, Int>>) {
    if (mix.isEmpty()) return
    val p = LocalPalette.current
    val most = mix.first().second
    Card {
        Text(stringResource(R.string.mix_title), color = p.ink, style = MaterialTheme.typography.titleLarge)
        val kcal = mix.fold(Intake()) { sum, (id, ml) -> sum + Drink.byId(id).intake(ml) }.roundKcal
        Text(stringResource(R.string.mix_subtitle, formatMl(kcal)), color = p.inkSoft, style = MaterialTheme.typography.bodyMedium)
        for ((id, ml) in mix) {
            val drink = Drink.byId(id)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Image(painterResource(drink.image), null, Modifier.size(40.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(stringResource(drink.label), color = p.ink, style = MaterialTheme.typography.labelLarge)
                        val drinkKcal = drink.intake(ml).roundKcal
                        val amount = stringResource(R.string.ml, formatMl(ml))
                        Text(
                            if (drinkKcal == 0) amount else amount + " · " + stringResource(R.string.kcal_exact, formatMl(drinkKcal)),
                            color = p.inkSoft, style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(p.field)) {
                        Box(Modifier.fillMaxWidth((ml.toFloat() / most).coerceAtLeast(0.05f)).height(12.dp).clip(CircleShape).background(Color(drink.argb)))
                    }
                }
            }
        }
    }
}
