package com.marklechtermann.sipwell.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.marklechtermann.sipwell.R

/** A serving size that is offered as a shortcut, for example a mug of 300 ml. */
data class Serving(@param:StringRes val label: Int, val ml: Int)

/**
 * Everything Axel accepts. [id] is stored in the database: never rename or reuse one.
 * [argb] is the colour of the drink in the statistics.
 */
enum class Drink(
    val id: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val image: Int,
    val argb: Long,
    val servings: List<Serving>,
) {
    WATER("water", R.string.drink_water, R.drawable.drink_water, 0xFF2D9CDB, Servings.water),
    SPARKLING("sparkling", R.string.drink_sparkling, R.drawable.drink_sparkling, 0xFF7CC8F0, Servings.water),
    TEA("tea", R.string.drink_tea, R.drawable.drink_tea, 0xFFC98A2B, Servings.mug),
    COFFEE("coffee", R.string.drink_coffee, R.drawable.drink_coffee, 0xFF1F6A68, Servings.coffee),
    COLA("cola", R.string.drink_cola, R.drawable.drink_cola, 0xFFD62B1F, Servings.soda),
    FANTA("fanta", R.string.drink_fanta, R.drawable.drink_orangesoda, 0xFFF2741B, Servings.soda),
    SPRITE("sprite", R.string.drink_sprite, R.drawable.drink_lemonsoda, 0xFF5FB82E, Servings.soda),
    JUICE("juice", R.string.drink_juice, R.drawable.drink_juice, 0xFFFFA51F, Servings.juice),
    SCHORLE("schorle", R.string.drink_schorle, R.drawable.drink_schorle, 0xFFE8C021, Servings.glass),
    ICED_TEA("iced_tea", R.string.drink_iced_tea, R.drawable.drink_icedtea, 0xFFF08A4B, Servings.soda),
    MILK("milk", R.string.drink_milk, R.drawable.drink_milk, 0xFF9DB7D5, Servings.juice),
    COCOA("cocoa", R.string.drink_cocoa, R.drawable.drink_cocoa, 0xFF6A3AA0, Servings.mug),
    SMOOTHIE("smoothie", R.string.drink_smoothie, R.drawable.drink_smoothie, 0xFFD9486E, Servings.juice),
    ENERGY("energy", R.string.drink_energy, R.drawable.drink_energy, 0xFF1557E0, Servings.energy),
    ;

    companion object {
        fun byId(id: String): Drink = entries.firstOrNull { it.id == id } ?: WATER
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
