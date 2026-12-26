package com.marklechtermann.sipwell.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.marklechtermann.sipwell.R
import com.marklechtermann.sipwell.logic.Intake

/** A serving size that is offered as a shortcut, for example a mug of 300 ml. */
data class Serving(@param:StringRes val label: Int, val ml: Int)

/**
 * Everything Axel accepts. [id] is stored in the database: never rename or reuse one.
 * [argb] is the colour of the drink in the statistics. The calories and the sugar are rough averages.
 */
enum class Drink(
    val id: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val image: Int,
    val argb: Long,
    val servings: List<Serving>,
    private val kcalPer100Ml: Int = 0,
    /** Grams of free sugar per 100 ml: juice counts, the natural sugar in milk does not. */
    private val sugarPer100Ml: Double = 0.0,
    /** How much of it counts for the goal, in percent. Alcohol makes the body lose water again. */
    private val countsPercent: Int = 100,
    /** The serving that is selected first. */
    val usual: Serving = servings.first(),
) {
    WATER("water", R.string.drink_water, R.drawable.drink_water, 0xFF2D9CDB, Servings.water),
    SPARKLING("sparkling", R.string.drink_sparkling, R.drawable.drink_sparkling, 0xFF7CC8F0, Servings.water),
    TEA("tea", R.string.drink_tea, R.drawable.drink_tea, 0xFFC98A2B, Servings.mug),
    COFFEE("coffee", R.string.drink_coffee, R.drawable.drink_coffee, 0xFF1F6A68, Servings.coffee, 2, usual = Servings.coffee[1]),
    LATTE("latte", R.string.drink_latte, R.drawable.drink_latte, 0xFFB07A4F, Servings.latte, 44, usual = Servings.latte[1]),
    COCOA("cocoa", R.string.drink_cocoa, R.drawable.drink_cocoa, 0xFF6A3AA0, Servings.mug, 80, 5.0),
    MILK("milk", R.string.drink_milk, R.drawable.drink_milk, 0xFF9DB7D5, Servings.juice, 55),
    SMOOTHIE("smoothie", R.string.drink_smoothie, R.drawable.drink_smoothie, 0xFFD9486E, Servings.juice, 55, 11.5),

    /** Was only cola at first and keeps that id. */
    SOFT_DRINK("cola", R.string.drink_soft_drink, R.drawable.drink_cola, 0xFFD62B1F, Servings.soda, 40, 10.0),
    ZERO("zero", R.string.drink_zero, R.drawable.drink_zero, 0xFF5B6072, Servings.soda),
    ICED_TEA("iced_tea", R.string.drink_iced_tea, R.drawable.drink_icedtea, 0xFFF08A4B, Servings.soda, 28, 6.5),
    ENERGY("energy", R.string.drink_energy, R.drawable.drink_energy, 0xFF1557E0, Servings.energy, 46, 11.0),
    JUICE("juice", R.string.drink_juice, R.drawable.drink_juice, 0xFFFFA51F, Servings.juice, 45, 10.0),
    SCHORLE("schorle", R.string.drink_schorle, R.drawable.drink_schorle, 0xFFE8C021, Servings.glass, 25, 5.5),
    BEER("beer", R.string.drink_beer, R.drawable.drink_beer, 0xFFD99A00, Servings.beer, 42, countsPercent = 50, usual = Servings.beer[1]),
    WINE("wine", R.string.drink_wine, R.drawable.drink_wine, 0xFF8E1F4B, Servings.wine, 80, countsPercent = 0, usual = Servings.wine[1]),
    ;

    val isAlcohol: Boolean get() = this == BEER || this == WINE

    /** The part of [ml] that fills the tank. */
    fun counted(ml: Int): Int = ml * countsPercent / 100

    fun intake(ml: Int) = Intake(kcalPer100Ml * ml / 100.0, sugarPer100Ml * ml / 100)

    companion object {
        /** Ids of drinks that were merged into another one. The diary still has them. */
        private val MERGED = mapOf("fanta" to SOFT_DRINK, "sprite" to SOFT_DRINK)

        fun byId(id: String): Drink = entries.firstOrNull { it.id == id } ?: MERGED[id] ?: WATER
    }
}

private object Servings {
    val water = listOf(
        Serving(R.string.size_glass, 250), Serving(R.string.size_big_glass, 330),
        Serving(R.string.size_small_bottle, 500), Serving(R.string.size_bottle, 750), Serving(R.string.size_big_bottle, 1000),
    )
    val mug = listOf(
        Serving(R.string.size_cup, 200), Serving(R.string.size_mug, 300),
        Serving(R.string.size_big_mug, 400), Serving(R.string.size_pot, 1000),
    )
    val coffee = listOf(
        Serving(R.string.size_espresso, 40), Serving(R.string.size_cup, 150),
        Serving(R.string.size_mug, 250), Serving(R.string.size_to_go, 350),
    )
    val latte = listOf(
        Serving(R.string.size_cup, 150), Serving(R.string.size_mug, 250), Serving(R.string.size_to_go, 350),
    )
    val beer = listOf(Serving(R.string.size_small_beer, 330), Serving(R.string.size_beer, 500))
    val wine = listOf(Serving(R.string.size_small_glass, 100), Serving(R.string.size_glass, 200))
    val soda = listOf(
        Serving(R.string.size_glass, 200), Serving(R.string.size_can, 330),
        Serving(R.string.size_small_bottle, 500), Serving(R.string.size_big_bottle, 1000),
    )
    val juice = listOf(
        Serving(R.string.size_small_glass, 150), Serving(R.string.size_glass, 250), Serving(R.string.size_big_glass, 400),
    )
    val glass = listOf(
        Serving(R.string.size_small_glass, 200), Serving(R.string.size_big_glass, 400), Serving(R.string.size_small_bottle, 500),
    )
    val energy = listOf(Serving(R.string.size_small_can, 250), Serving(R.string.size_can, 330), Serving(R.string.size_big_can, 500))
}
