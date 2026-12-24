package com.marklechtermann.sipwell.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.marklechtermann.sipwell.R

/** Morning in the lagoon by day, glowing corals by night. */
class Palette(
    val dark: Boolean,
    @param:DrawableRes val scene: Int,
    /** Where the corals stand on the sand, as a share of the image height. */
    val sceneFloor: Float,
    /** Above this share of the image there is only sky, which may be stretched. */
    val sceneSky: Float,
    val sand: Color,
    val page: Color,
    val card: Color,
    val field: Color,
    val ink: Color,
    val inkSoft: Color,
    val waterTop: Color,
    val waterDeep: Color,
    val waterBack: Color,
    val foam: Color,
    val action: Color,
    val onAction: Color,
    val water: Color,
)

private val Day = Palette(
    dark = false, scene = R.drawable.scene_day, sceneFloor = 0.735f, sceneSky = 0.36f,
    sand = Color(0xFFE8B97A), page = Color(0xFFFFF3DF), card = Color(0xFFFFFCF6), field = Color(0xFFFBE6CB),
    ink = Color(0xFF143642), inkSoft = Color(0xFF55656A),
    waterTop = Color(0xFF45CFE0), waterDeep = Color(0xFF0A6F9C), waterBack = Color(0xFF1FA5C4), foam = Color(0xFFF2FFFF),
    action = Color(0xFFD5345C), onAction = Color.White, water = Color(0xFF1C9CBD),
)

private val Night = Palette(
    dark = true, scene = R.drawable.scene_night, sceneFloor = 0.87f, sceneSky = 0.52f,
    sand = Color(0xFF2A2350), page = Color(0xFF0F1240), card = Color(0xFF1E2059), field = Color(0xFF2C2E70),
    ink = Color(0xFFF3F1FF), inkSoft = Color(0xFFB9B8E0),
    waterTop = Color(0xFF2FC4D6), waterDeep = Color(0xFF123A8C), waterBack = Color(0xFF2570C0), foam = Color(0xFFBFFBFF),
    action = Color(0xFFFF7D97), onAction = Color(0xFF3A0716), water = Color(0xFF3FC6DB),
)

val LocalPalette = staticCompositionLocalOf { Day }

/** Fat and bubbly: numbers, titles, and whatever Axel would shout. */
val Bubbly = FontFamily(Font(R.font.bagel_fat_one))

@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int) =
    Font(R.font.nunito, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Nunito = FontFamily(nunito(600), nunito(800))

@Composable
fun SipwellTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val p = if (dark) Night else Day
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val base = Typography()
    fun TextStyle.nunito() = copy(fontFamily = Nunito, fontWeight = FontWeight.SemiBold)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(
            colorScheme = scheme.copy(
                primary = p.action, onPrimary = p.onAction, secondary = p.water,
                background = p.page, onBackground = p.ink, surface = p.page, onSurface = p.ink,
                surfaceContainerLow = p.page, surfaceContainerHighest = p.field, onSurfaceVariant = p.inkSoft,
                outline = p.inkSoft, inverseSurface = p.ink, inverseOnSurface = p.page, inversePrimary = p.waterTop,
            ),
            typography = Typography(
                displayLarge = base.displayLarge.copy(fontFamily = Bubbly),
                headlineLarge = base.headlineLarge.copy(fontFamily = Bubbly),
                headlineMedium = base.headlineMedium.copy(fontFamily = Bubbly),
                titleLarge = base.titleLarge.copy(fontFamily = Bubbly),
                titleMedium = base.titleMedium.nunito().copy(fontWeight = FontWeight.ExtraBold),
                bodyLarge = base.bodyLarge.nunito(),
                bodyMedium = base.bodyMedium.nunito(),
                bodySmall = base.bodySmall.nunito(),
                labelLarge = base.labelLarge.nunito().copy(fontWeight = FontWeight.ExtraBold),
                labelMedium = base.labelMedium.nunito().copy(fontWeight = FontWeight.ExtraBold),
            ),
            content = content,
        )
    }
}
