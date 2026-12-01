package dev.kevin.kevlumen.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevlumen.resources.Res
import dev.kevin.kevlumen.resources.cormorant_medium
import dev.kevin.kevlumen.resources.cormorant_medium_italic
import dev.kevin.kevlumen.resources.cormorant_semibold
import dev.kevin.kevlumen.resources.outfit_light
import dev.kevin.kevlumen.resources.outfit_medium
import dev.kevin.kevlumen.resources.outfit_regular
import dev.kevin.kevlumen.resources.outfit_semibold
import org.jetbrains.compose.resources.Font

/** Typographie du jeu web : Cormorant Garamond (titres) et Outfit (texte), embarquées. */
@Immutable
data class LumenTypography(
    val display: TextStyle,
    val title: TextStyle,
    val hudTitle: TextStyle,
    val chapter: TextStyle,
    val tagline: TextStyle,
    val overline: TextStyle,
    val body: TextStyle,
    val bodyDim: TextStyle,
    val button: TextStyle,
    val buttonMain: TextStyle,
    val phrase: TextStyle,
    val levelNumber: TextStyle,
    val caption: TextStyle,
    val badge: TextStyle,
)

@Composable
@Suppress("LongMethod")
fun lumenTypography(): LumenTypography {
    val serif =
        FontFamily(
            Font(Res.font.cormorant_medium, FontWeight.Medium),
            Font(Res.font.cormorant_semibold, FontWeight.SemiBold),
            Font(Res.font.cormorant_medium_italic, FontWeight.Medium, FontStyle.Italic),
        )
    val sans =
        FontFamily(
            Font(Res.font.outfit_light, FontWeight.Light),
            Font(Res.font.outfit_regular, FontWeight.Normal),
            Font(Res.font.outfit_medium, FontWeight.Medium),
            Font(Res.font.outfit_semibold, FontWeight.SemiBold),
        )
    return LumenTypography(
        display =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.Medium,
                fontSize = 84.sp,
                lineHeight = 80.sp,
                letterSpacing = (-0.01).em,
            ),
        title =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.Medium,
                fontSize = 42.sp,
                lineHeight = 44.sp,
                color = LumenColors.Ink,
            ),
        hudTitle =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                lineHeight = 23.sp,
                color = LumenColors.Ink,
            ),
        chapter =
            TextStyle(
                fontFamily = serif,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                fontSize = 21.sp,
                color = LumenColors.Accent,
            ),
        tagline =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                letterSpacing = 0.3.em,
                color = LumenColors.Dim,
            ),
        overline =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                letterSpacing = 0.14.em,
                color = LumenColors.Dim,
            ),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = LumenColors.Ink,
            ),
        bodyDim =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = LumenColors.Dim,
            ),
        button =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                letterSpacing = 0.05.em,
                color = LumenColors.Ink,
            ),
        buttonMain =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                letterSpacing = 0.02.em,
                color = LumenColors.OnAction,
            ),
        phrase =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                color = LumenColors.Gold,
            ),
        levelNumber = TextStyle(fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = LumenColors.Ink),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, color = LumenColors.Dim),
        badge = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = LumenColors.Night),
    )
}

val LocalLumenTypography = staticCompositionLocalOf<LumenTypography> { error("LumenTheme absent") }
