package com.marklechtermann.sipwell.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.data.Drink
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private const val COLUMNS = 4
private const val STEP = 10
private const val MAX_ML = 2000

/** First the drink, then the amount. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrinkSheet(onDismiss: () -> Unit, onPour: (Drink, Int) -> Unit) {
    val p = LocalPalette.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismiss, sheetState = sheet, containerColor = p.page, shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)) {
        DrinkPicker { drink, ml ->
            scope.launch { sheet.hide() }.invokeOnCompletion {
                onDismiss()
                onPour(drink, ml)
            }
        }
    }
}

@Composable
fun DrinkPicker(onPour: (Drink, Int) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf<Drink?>(null) }
    AnimatedContent(chosen, label = "step") { drink ->
        if (drink == null) DrinkGrid { chosen = it }
        else AmountPicker(drink, onBack = { chosen = null }) { onPour(drink, it) }
    }
}

@Composable
private fun DrinkGrid(onChoose: (Drink) -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.pick_title), Modifier.padding(start = 6.dp, bottom = 6.dp), p.ink, style = MaterialTheme.typography.headlineMedium)
        for (row in Drink.entries.chunked(COLUMNS)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (drink in row) Squishy({ onChoose(drink) }, Modifier.weight(1f)) {
                Column(Modifier.padding(top = 12.dp, bottom = 10.dp, start = 2.dp, end = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(drink.image), null, Modifier.size(64.dp))
                    Text(
                        stringResource(drink.label), Modifier.padding(top = 6.dp), p.ink,
                        style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun AmountPicker(drink: Drink, onBack: () -> Unit, onPour: (Int) -> Unit) {
    val p = LocalPalette.current
    var ml by rememberSaveable { mutableIntStateOf(drink.usual.ml) }
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_back, R.string.back, onBack)
            Text(stringResource(drink.label), color = p.ink, style = MaterialTheme.typography.headlineMedium)
        }
        // The vessel grows with the amount. The square root keeps an espresso visible and a big bottle on the screen.
        val share = sqrt(ml / 1000f).coerceIn(0.2f, 1.15f)
        val size by animateFloatAsState(0.42f + 0.58f * share, spring(dampingRatio = 0.45f, stiffness = 380f), label = "vessel")
        Box(Modifier.height(200.dp), Alignment.BottomCenter) {
            Image(
                painterResource(drink.image), null,
                Modifier.size(180.dp).graphicsLayer {
                    scaleX = size
                    scaleY = size
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
            )
        }
        Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
            RoundButton(R.drawable.ic_minus, R.string.less, { ml -= STEP }, size = 56.dp, enabled = ml > STEP)
            Text(
                stringResource(R.string.ml, formatMl(ml)), Modifier.size(width = 184.dp, height = 56.dp), p.ink,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 54.sp),
                textAlign = TextAlign.Center, maxLines = 1,
            )
            RoundButton(R.drawable.ic_plus, R.string.more, { ml += STEP }, size = 56.dp, enabled = ml < MAX_ML)
        }
        Text(intakeText(drink.intake(ml)), Modifier.padding(top = 4.dp), p.inkSoft, style = MaterialTheme.typography.bodyLarge)
        val counted = drink.counted(ml)
        if (counted < ml) Text(
            if (counted == 0) stringResource(R.string.counts_nothing) else stringResource(R.string.counts_partly, formatMl(counted)),
            color = p.inkSoft, style = MaterialTheme.typography.bodyLarge,
        )
        Row(
            Modifier.padding(vertical = 18.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            Arrangement.spacedBy(10.dp),
        ) {
            for (serving in drink.servings) {
                val selected = serving.ml == ml
                Squishy({ ml = serving.ml }, color = if (selected) p.water else p.card, shape = RoundedCornerShape(20.dp)) {
                    val text = if (!selected) p.ink else if (p.dark) p.page else Color.White
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(serving.label), color = text, style = MaterialTheme.typography.labelLarge)
                        Text(stringResource(R.string.ml, formatMl(serving.ml)), color = text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        ActionButton(stringResource(R.string.pour), { onPour(ml) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), R.drawable.ic_drop)
    }
}
