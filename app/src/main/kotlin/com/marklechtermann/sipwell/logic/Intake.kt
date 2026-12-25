package com.marklechtermann.sipwell.logic

import kotlin.math.roundToInt

private const val GRAMS_PER_CUBE = 3

/** The WHO advises at most 50 g of free sugar a day, better 25 g, for food and drinks together. */
const val MAX_CUBES = 16
const val BETTER_CUBES = 8

/** What comes along with the water. The values are estimates, so they are only shown rounded. */
data class Intake(val kcal: Double = 0.0, val sugarGrams: Double = 0.0) {
    /** Calories in steps of five. */
    val roundKcal: Int get() = (kcal / 5).roundToInt() * 5

    val cubes: Int get() = (sugarGrams / GRAMS_PER_CUBE).roundToInt()

    operator fun plus(other: Intake) = Intake(kcal + other.kcal, sugarGrams + other.sugarGrams)
}
