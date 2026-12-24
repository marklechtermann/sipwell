package com.marklechtermann.sipwell.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The surface of the water: a row of columns on springs that pull each other along, so a splash travels as a wave, and
 * a tilted phone makes the water slosh. Lengths are in dp, positions across are 0..1. Plain Kotlin, no Android classes.
 */
class WaterSim(private val random: Random = Random.Default) {
    private val height = FloatArray(COLUMNS)
    private val speed = FloatArray(COLUMNS)
    var time = 0f
        private set

    val particles = ArrayList<Particle>()
    val bubbles = List(14) { Bubble(random.nextFloat(), random.nextFloat(), 1.5f + random.nextFloat() * 4f, 0.05f + random.nextFloat() * 0.1f) }

    class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, val size: Float, val color: Color?, var life: Float, var spin: Float)

    class Bubble(var x: Float, var y: Float, val size: Float, val speed: Float)

    /** [slope] is the rise of the resting surface from the left to the right edge, in dp. */
    fun step(seconds: Float, slope: Float) {
        // Small fixed steps keep the springs stable when a frame takes long.
        var left = seconds.coerceAtMost(0.05f)
        while (left > 0f) {
            val dt = left.coerceAtMost(1f / 120f)
            for (i in 0 until COLUMNS) {
                val rest = slope * (i / (COLUMNS - 1f) - 0.5f)
                val before = height[if (i == 0) 0 else i - 1]
                val after = height[if (i == COLUMNS - 1) i else i + 1]
                speed[i] += (STIFFNESS * (rest - height[i]) + SPREAD * (before + after - 2 * height[i]) - DAMPING * speed[i]) * dt
            }
            for (i in 0 until COLUMNS) height[i] = (height[i] + speed[i] * dt).coerceIn(-70f, 70f)
            left -= dt
        }
        time += seconds
        for (b in bubbles) {
            b.y += b.speed * seconds
            if (b.y > 1f) {
                b.y = 0f
                b.x = random.nextFloat()
            }
        }
        for (p in particles) {
            p.vy += (if (p.color == null) 900f else 420f) * seconds
            if (p.color != null) p.vx *= 1f - 1.2f * seconds
            p.x += p.vx * seconds
            p.y += p.vy * seconds
            p.life -= seconds
        }
        particles.removeAll { it.life <= 0f }
    }

    /** Height of the surface above its resting level at [x] (0..1), including the gentle swell. */
    fun surface(x: Float): Float {
        val at = x.coerceIn(0f, 1f) * (COLUMNS - 1)
        val i = at.toInt().coerceAtMost(COLUMNS - 2)
        val f = at - i
        // A smooth step between the columns, so the line has no corners.
        val s = f * f * (3 - 2 * f)
        val swell = 3.5f * sin(x * 7f + time * 1.7f) + 2f * sin(x * 13f - time * 2.3f)
        return height[i] * (1 - s) + height[i + 1] * s + swell
    }

    /** Something falls in at [x]. [strength] of 1 is a glass of water. [y] and [width] place the droplets, in dp. */
    fun splash(x: Float, y: Float, width: Float, strength: Float) {
        for (i in 0 until COLUMNS) {
            val distance = abs(i / (COLUMNS - 1f) - x) * 7f
            if (distance < 1f) speed[i] -= 330f * strength * (0.5f + 0.5f * cos(distance * PI.toFloat()))
        }
        repeat((16 * strength).toInt().coerceIn(8, 34)) {
            val angle = (-90f + random.nextFloat() * 90f - 45f) * PI.toFloat() / 180f
            val v = (170f + random.nextFloat() * 260f) * (0.7f + 0.3f * strength)
            particles += Particle(x * width, y, cos(angle) * v * 0.7f, sin(angle) * v, 2f + random.nextFloat() * 5f, null, 1.1f, 0f)
        }
    }

    /** A gentle push, for example when Axel is poked. */
    fun nudge(x: Float) {
        for (i in 0 until COLUMNS) {
            val distance = abs(i / (COLUMNS - 1f) - x) * 5f
            if (distance < 1f) speed[i] -= 110f * (1 - distance)
        }
    }

    fun confetti(width: Float, y: Float) = repeat(90) {
        val left = it % 2 == 0
        particles += Particle(
            x = if (left) 0f else width, y = y,
            vx = (80f + random.nextFloat() * 330f) * if (left) 1 else -1,
            vy = -(260f + random.nextFloat() * 380f),
            size = 5f + random.nextFloat() * 6f,
            color = CONFETTI[random.nextInt(CONFETTI.size)], life = 2.6f + random.nextFloat(), spin = random.nextFloat() * 720f - 360f,
        )
    }

    private companion object {
        const val COLUMNS = 36
        const val STIFFNESS = 26f
        const val SPREAD = 520f
        const val DAMPING = 1.7f
        val CONFETTI = listOf(Color(0xFFFFC93C), Color(0xFFFF7D97), Color(0xFFFFFFFF), Color(0xFF7BE0C3), Color(0xFFFF9A3C))
    }
}
