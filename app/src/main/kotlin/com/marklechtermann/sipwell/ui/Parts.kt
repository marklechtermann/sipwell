package com.marklechtermann.sipwell.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.logic.Intake
import java.text.NumberFormat

fun formatMl(ml: Int): String = NumberFormat.getIntegerInstance().format(ml)

/** For example "about 130 kcal · 11 sugar cubes". The cubes are left out when there are none. */
@Composable
fun intakeText(intake: Intake): String {
    val kcal = if (intake.roundKcal == 0) stringResource(R.string.no_kcal) else stringResource(R.string.kcal, formatMl(intake.roundKcal))
    return if (intake.cubes == 0) kcal else kcal + " · " + pluralStringResource(R.plurals.cubes, intake.cubes, intake.cubes)
}

/** A surface that gives way under the finger. */
@Composable
fun Squishy(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = LocalPalette.current.card,
    enabled: Boolean = true,
    label: String? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.4f, stiffness = 700f), label = "squish")
    Box(
        modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(color)
            .clickable(source, null, enabled, label, Role.Button, onClick),
        Alignment.Center,
    ) { content() }
}

@Composable
fun RoundButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = LocalPalette.current.card,
    tint: Color = LocalPalette.current.ink,
    enabled: Boolean = true,
) {
    Squishy(onClick, modifier.size(size), CircleShape, color, enabled) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp), tint)
    }
}

@Composable
fun ActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null) {
    val p = LocalPalette.current
    Squishy(onClick, modifier.heightIn(min = 60.dp), CircleShape, p.action) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            if (icon != null) Icon(painterResource(icon), null, Modifier.size(24.dp), p.onAction)
            Text(text, color = p.onAction, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}

/** Title row of the two pages behind the home screen. */
@Composable
fun PageHeader(@StringRes title: Int, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        RoundButton(R.drawable.ic_back, R.string.back, onBack)
        Text(
            stringResource(title), Modifier.semantics { heading() },
            color = LocalPalette.current.ink, style = MaterialTheme.typography.headlineLarge,
        )
    }
}

