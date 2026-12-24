package com.marklechtermann.sipwell.ui

import android.animation.ValueAnimator
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.data.Drink
import com.marklechtermann.sipwell.logic.Mood
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * How each mood sits in the water: [waterline] is the share of the picture above the surface, null means it stands on the sand,
 * where [sink] is how far it reaches below the floor line, in dp.
 */
private class Pose(val image: Int, val waterline: Float?, val scale: Float, val sink: Float = 26f)

private val Mood.pose: Pose
    get() = when (this) {
        Mood.DRY -> Pose(R.drawable.axel_dry, null, 1f, sink = -14f)
        Mood.THIRSTY -> Pose(R.drawable.axel_thirsty, null, 1.02f)
        Mood.OK -> Pose(R.drawable.axel_ok, 0.84f, 1f)
        Mood.HAPPY -> Pose(R.drawable.axel_happy, 0.86f, 1.05f)
        Mood.GOAL -> Pose(R.drawable.axel_goal, 0.72f, 1.05f)
        Mood.FULL -> Pose(R.drawable.axel_full, 0.72f, 1.05f)
    }

class TankState {
    internal val sim = WaterSim()
    internal val falling = mutableStateListOf<Falling>()
    internal var width = 400f
    internal var waterY = 400f
    private var nextId = 0

    internal class Falling(val id: Int, val drink: Drink, val ml: Int, val x: Float)

    /** Confetti from both sides, for the moment the goal is reached. */
    fun celebrate() = sim.confetti(width, waterY)

    /** Lets the drink fall into the tank. */
    fun pour(drink: Drink, ml: Int) {
        // Left or right of Axel, never on his head.
        val x = if (Random.nextBoolean()) 0.13f + Random.nextFloat() * 0.08f else 0.79f + Random.nextFloat() * 0.08f
        falling += Falling(nextId++, drink, ml, x)
    }
}

/**
 * The home screen's stage: sky, sand, the water at the height of today's [progress], and Axel in it.
 * [top] is the end of the header and [bottom] the height of the controls; the tank fills what is between them.
 */
@Composable
fun Tank(
    state: TankState,
    progress: Float,
    goal: Int,
    mood: Mood,
    top: Dp,
    bottom: Dp,
    onPoke: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val sim = state.sim
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    var frame by remember { mutableFloatStateOf(0f) }
    val slope = rememberTilt()

    LaunchedEffect(Unit) {
        // The system switch "remove animations" also calms the water.
        if (!ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            sim.step((now - last) / 1e9f, slope())
            last = now
            frame = sim.time
        }
    }

    // The level follows the drink with a small delay, so it rises when the drink hits the water.
    val level by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1.08f),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessVeryLow),
        label = "level",
    )

    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = maxWidth.value
        val floor = (maxHeight - bottom).value
        val axelSize = min(min(width * 0.56f, 250f), (floor - top.value) * 0.6f)
        // At 100 % there is still room for the part of Axel that sticks out of the water.
        val full = top.value + axelSize * 0.86f
        fun surfaceY(share: Float) = floor + 14f - (floor + 14f - full) * share

        SideEffect {
            state.width = width
            state.waterY = surfaceY(1f) + 120f
        }

        Scene(floor)

        Canvas(Modifier.fillMaxSize()) {
            frame
            val back = wave(surfaceY(level) - 7f) { x -> sim.surface(1f - x) * 0.8f }
            if (level > 0.004f) drawPath(back, Brush.verticalGradient(listOf(p.waterBack.copy(alpha = 0.6f), p.waterBack.copy(alpha = 0.3f)), surfaceY(level) * density, size.height))
        }

        val pose = mood.pose
        val afloat by animateFloatAsState(if (pose.waterline != null) 1f else 0f, spring(stiffness = Spring.StiffnessLow), label = "afloat")
        val wobble = remember { Animatable(0f) }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(axelSize.dp)
                .graphicsLayer {
                    frame
                    val line = pose.waterline ?: 1f
                    val surface = surfaceY(level) - sim.surface(0.5f)
                    val swimming = surface - axelSize * line
                    val standing = floor + pose.sink - axelSize
                    // Whoever floats never sinks into the sand.
                    val y = min(swimming, standing) * afloat + standing * (1 - afloat)
                    translationY = y * density
                    val tilt = (sim.surface(0.62f) - sim.surface(0.38f)) * 0.55f
                    rotationZ = -tilt * afloat + wobble.value * 9f + if (afloat > 0.5f) sin(sim.time * 1.1f) * 1.6f else 0f
                    val breathe = 1f + sin(sim.time * 2.1f) * 0.012f
                    transformOrigin = TransformOrigin(0.5f, 0.92f)
                    scaleX = pose.scale * (2f - breathe) * (1f + wobble.value * 0.06f)
                    scaleY = pose.scale * breathe * (1f - wobble.value * 0.06f)
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClickLabel = stringResource(R.string.axel), role = Role.Image,
                ) {
                    sim.nudge(0.5f)
                    scope.launch {
                        wobble.snapTo(1f)
                        wobble.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 260f))
                    }
                    onPoke()
                },
        ) {
            AnimatedContent(
                targetState = pose.image,
                transitionSpec = {
                    (scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.6f) + fadeIn(tween(160))) togetherWith
                        (scaleOut(tween(180), targetScale = 0.8f) + fadeOut(tween(180)))
                },
                label = "mood",
            ) { image ->
                Image(painterResource(image), stringResource(R.string.axel), Modifier.fillMaxSize(), Alignment.BottomCenter, ContentScale.Fit)
            }
        }

        val measurer = rememberTextMeasurer()
        val scaleStyle = MaterialTheme.typography.labelMedium
        Canvas(Modifier.fillMaxSize()) {
            frame
            val y = surfaceY(level)
            if (level > 0.004f) {
                val front = wave(y) { sim.surface(it) }
                drawPath(front, Brush.verticalGradient(0f to p.waterTop.copy(alpha = 0.5f), 0.4f to p.waterDeep.copy(alpha = 0.52f), 1f to p.waterDeep.copy(alpha = 0.88f), startY = y * density, endY = size.height))
                sunbeams(sim, y, p)
                for (b in sim.bubbles) {
                    val by = size.height + (y * density - size.height) * b.y
                    val bx = b.x * size.width + sin(sim.time * 2f + b.x * 20f) * 5f * density
                    drawCircle(p.foam.copy(alpha = 0.34f), b.size * density, Offset(bx, by))
                    drawCircle(Color.White.copy(alpha = 0.6f), b.size * density * 0.28f, Offset(bx - b.size * density * 0.3f, by - b.size * density * 0.3f))
                }
                drawPath(crest(y) { sim.surface(it) }, p.foam.copy(alpha = 0.9f), style = Stroke(3f * density, cap = StrokeCap.Round))
                drawPath(crest(y + 6f) { sim.surface(it) }, p.foam.copy(alpha = 0.22f), style = Stroke(5f * density, cap = StrokeCap.Round))
            }
            // The scale on the glass.
            for (quarter in 1..4) {
                val at = surfaceY(quarter / 4f)
                val wet = at > y
                val color = if (wet) Color.White else p.ink
                val label = measurer.measure(formatMl(goal * quarter / 4), scaleStyle)
                val length = if (quarter == 4) 20f else 12f
                drawLine(color.copy(alpha = 0.7f), Offset(size.width - length * density, at * density), Offset(size.width, at * density), 3f * density, StrokeCap.Round)
                drawText(label, color.copy(alpha = 0.85f), Offset(size.width - (length + 6f) * density - label.size.width, at * density - label.size.height / 2f))
            }
            for (q in sim.particles) {
                val fade = q.life.coerceIn(0f, 0.4f) / 0.4f
                val center = Offset(q.x * density, q.y * density)
                if (q.color == null) {
                    drawCircle(p.waterTop.copy(alpha = 0.9f * fade), q.size * density * 0.8f, center)
                    drawCircle(Color.White.copy(alpha = 0.7f * fade), q.size * density * 0.25f, center - Offset(q.size * density * 0.25f, q.size * density * 0.25f))
                } else rotate(q.spin * q.life, center) {
                    drawRoundRect(q.color.copy(alpha = fade), center - Offset(q.size * density / 2, q.size * density / 3), Size(q.size * density, q.size * density * 0.66f), CornerRadius(2f * density))
                }
            }
        }

        for (drop in state.falling) key(drop.id) {
            val fall = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                val target = surfaceY(level)
                fall.animateTo(1f, tween(460, easing = FastOutLinearInEasing))
                sim.splash(drop.x, target, width, (drop.ml / 300f).coerceIn(0.5f, 2f))
                fall.animateTo(1.35f, tween(260))
                state.falling.remove(drop)
            }
            Image(
                painterResource(drop.drink.image), null,
                Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        val target = surfaceY(level) - 42f
                        translationX = (drop.x * width - 42f) * density
                        translationY = (-90f + (target + 90f) * fall.value) * density
                        rotationZ = (fall.value - 0.4f) * if (drop.x < 0.5f) 38f else -38f
                        alpha = 1f - ((fall.value - 1f) / 0.35f).coerceIn(0f, 1f)
                    },
            )
        }
    }
}

/** The painted lagoon. The sky part stretches with the screen, the sand with the corals keeps its shape. */
@Composable
private fun Scene(floor: Float) {
    val p = LocalPalette.current
    val image = ImageBitmap.imageResource(p.scene)
    Canvas(Modifier.fillMaxSize()) {
        val scale = size.width / image.width
        val skyRow = (image.height * p.sceneSky).toInt()
        // The corals stand a little above the controls.
        val groundTop = floor * density - (p.sceneFloor * image.height - skyRow) * scale
        val groundHeight = (image.height - skyRow) * scale
        drawRect(p.sand)
        fun slice(from: Int, rows: Int, y: Float, height: Float) = drawImage(
            image, IntOffset(0, from), IntSize(image.width, rows),
            IntOffset(0, y.toInt()), IntSize(size.width.toInt() + 1, height.toInt() + 2), filterQuality = FilterQuality.High,
        )
        slice(0, skyRow, 0f, groundTop.coerceAtLeast(0f))
        slice(skyRow, image.height - skyRow, groundTop, groundHeight)
        val end = groundTop + groundHeight
        if (end < size.height) {
            // Below the picture the sand goes on in one colour, softly joined.
            drawRect(Brush.verticalGradient(listOf(p.sand.copy(alpha = 0f), p.sand), end - 60 * density, end), Offset(0f, end - 60 * density), Size(size.width, size.height))
        }
    }
}

private fun DrawScope.crest(y: Float, surface: (Float) -> Float) = Path().apply {
    val steps = 48
    for (i in 0..steps) {
        val x = i / steps.toFloat()
        val at = (y - surface(x)) * density
        if (i == 0) moveTo(0f, at) else lineTo(x * size.width, at)
    }
}

private fun DrawScope.wave(y: Float, surface: (Float) -> Float) = crest(y, surface).apply {
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

private fun DrawScope.sunbeams(sim: WaterSim, y: Float, p: Palette) {
    val top = (y + 8f) * density
    val depth = (size.height - top) * 0.8f
    if (depth < 60 * density) return
    for (i in 0..3) {
        val x = size.width * (0.08f + i * 0.27f) + sin(sim.time * 0.5f + i) * 14f * density
        val w = (18f + i % 2 * 16f) * density
        val beam = Path().apply {
            moveTo(x, top)
            lineTo(x + w, top)
            lineTo(x + w * 2.2f - depth * 0.28f, top + depth)
            lineTo(x - w * 0.6f - depth * 0.28f, top + depth)
            close()
        }
        val glow = 0.10f + 0.05f * sin(sim.time * 0.9f + i * 1.7f)
        drawPath(beam, Brush.verticalGradient(listOf(p.foam.copy(alpha = glow), Color.Transparent), top, top + depth))
    }
}

/** The slope of the water in dp from edge to edge, from the accelerometer. Zero on a phone that lies flat or has no sensor. */
@Composable
private fun rememberTilt(): () -> Float {
    val context = LocalContext.current
    val slope = remember { FloatArray(1) }
    LifecycleResumeEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y) = event.values
                val upright = (hypot(x, y) / SensorManager.GRAVITY_EARTH).coerceIn(0f, 1f)
                val target = (-x / SensorManager.GRAVITY_EARTH * 150f * upright).coerceIn(-85f, 85f)
                slope[0] += (target - slope[0]) * 0.25f
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        onPauseOrDispose { manager.unregisterListener(listener) }
    }
    return { slope[0] }
}
