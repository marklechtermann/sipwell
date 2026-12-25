package com.marklechtermann.sipwell

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Drives the real activity with its real database and takes pictures on the way, in app/build/screenshots.
 * The water never stands still, so the clock is moved by hand.
 */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-rDE-w411dp-h891dp-xxhdpi")
class ScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<SipwellApp>()
    private val today = LocalDate.now()

    @Before
    fun setUp() {
        compose.mainClock.autoAdvance = false
    }

    private fun settle(ms: Long = 2500) {
        // In frames, so the water is simulated and not skipped.
        repeat(2) {
            compose.mainClock.advanceTimeBy(ms / 2)
            compose.waitForIdle()
        }
    }

    private fun shot(name: String) = captureScreenRoboImage(
        "build/screenshots/$name.png", RoborazziOptions(taskType = RoborazziTaskType.Record),
    )

    private fun seedPast() {
        val days = listOf(2100, 2300, 1450, 2000, 2600, 2050, 900, 2000, 1700, 2200)
        days.forEachIndexed { i, total ->
            val day = today.minusDays(i + 1L)
            app.diary.add("water", 500, day)
            app.diary.add("water", 250, day)
            app.diary.add(listOf("tea", "coffee", "schorle")[i % 3], 150, day)
            app.diary.add(listOf("water", "cola", "tea", "juice")[i % 4], total - 900, day)
        }
    }

    @Test
    fun `an empty day, one tap, undo`() {
        settle()
        shot("home_dry")
        compose.onNodeWithContentDescription("250 ml Wasser").performClick()
        compose.mainClock.advanceTimeBy(620)
        shot("home_splash")
        settle()
        assertEquals(250, app.diary.diary.value.total(today))
        shot("home_thirsty")
        compose.onNodeWithContentDescription("Rückgängig").performClick()
        settle()
        assertEquals(0, app.diary.diary.value.total(today))
    }

    @Test
    fun `pick a drink and an amount`() {
        app.diary.add("water", 750, today)
        settle()
        shot("home_ok")
        compose.onNodeWithText("Getränk eintragen").performClick()
        settle()
        shot("sheet_drinks")
        compose.onNodeWithText("Softdrink").performClick()
        settle()
        compose.onNodeWithText("Dose").performClick()
        compose.onNodeWithContentDescription("Mehr").performClick()
        settle()
        shot("sheet_amount")
        compose.onNodeWithText("Rein damit").performClick()
        settle()
        assertEquals("cola" to 340, app.diary.diary.value.on(today).last().let { it.drinkId to it.ml })
    }

    @Test
    fun `beer counts half and axel has something to say`() {
        app.diary.add("fanta", 330, today)
        app.diary.add("water", 500, today)
        settle()
        compose.onNodeWithText("Getränk eintragen").performClick()
        settle()
        compose.onNodeWithText("Bier").performClick()
        settle()
        shot("sheet_beer")
        compose.onNodeWithText("Davon zählen 250 ml fürs Ziel").assertExists()
        compose.onNodeWithText("Rein damit").performClick()
        settle()
        shot("home_beer")
        assertEquals(1080, app.diary.diary.value.total(today))
        app.diary.add("wine", 200, today)
        settle()
        shot("home_wine")
        assertEquals(1080, app.diary.diary.value.total(today))
        compose.onNodeWithContentDescription("Verlauf").performClick()
        settle()
        shot("history_beer")
        compose.onNodeWithText("Davon", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Softdrink entfernen").assertExists()
    }

    @Test
    fun `reaching the goal`() {
        seedPast()
        app.diary.add("water", 1700, today)
        settle()
        shot("home_happy")
        app.diary.add("water", 400, today)
        settle(1700)
        shot("home_goal")
        app.diary.add("tea", 1300, today)
        settle()
        shot("home_full")
    }

    @Test
    fun `history shows, adds and removes`() {
        seedPast()
        app.diary.add("coffee", 250, today)
        app.diary.add("water", 500, today)
        settle()
        compose.onNodeWithContentDescription("Verlauf").performClick()
        settle()
        shot("history")
        compose.onNodeWithContentDescription("Kaffee entfernen").performClick()
        settle()
        assertEquals(500, app.diary.diary.value.total(today))
        compose.onNodeWithText("Rückgängig").performClick()
        settle()
        assertEquals(750, app.diary.diary.value.total(today))
    }

    @Test
    fun `the goal can be changed`() {
        settle()
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        settle()
        compose.onNodeWithText("2.500").performClick()
        settle()
        assertEquals(2500, app.diary.diary.value.goal(today))
        compose.onNodeWithText("Axel nervt").performClick()
        settle()
        shot("settings")
        assertEquals(true, app.reminderSettings.plan.value.enabled)
    }

    @Test
    @Config(qualifiers = "+night")
    fun `the night looks good too`() {
        seedPast()
        app.diary.add("water", 1100, today)
        settle()
        shot("night_home")
        compose.onNodeWithText("Getränk eintragen").performClick()
        settle()
        shot("night_sheet")
        assertEquals(1, compose.onAllNodesWithText("Wasser").fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi")
    fun `a small phone in English`() {
        app.diary.add("water", 1500, today)
        settle()
        shot("small_home")
        compose.onNodeWithContentDescription("Settings").performClick()
        settle()
        shot("small_settings")
        compose.onNodeWithText("Your daily goal").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        settle()
        compose.onNodeWithText("Add a drink").performClick()
        settle()
        shot("small_sheet")
        compose.onNodeWithText("Beer").performClick()
        settle()
        shot("small_beer")
    }
}
