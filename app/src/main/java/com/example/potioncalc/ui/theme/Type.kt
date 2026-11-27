package com.example.potioncalc.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/**
 * Roboto Slab — заголовки, названия зелий, крупные цифры.
 * Roboto Condensed — основной текст, ингредиенты, подписи, кнопки.
 */
@OptIn(ExperimentalTextApi::class)
private fun loadFamily(context: Context, resName: String, fallback: FontFamily): FontFamily {
    val id = context.resources.getIdentifier(resName, "font", context.packageName)
    if (id == 0) return fallback
    return FontFamily(
        listOf(400, 500, 600, 700).map { w ->
            Font(id, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
        }
    )
}

@Composable
fun rememberAppTypography(): Typography {
    val context = LocalContext.current
    return remember(context) {
        val slab = loadFamily(context, "roboto_slab", FontFamily.Serif)
        val cond = loadFamily(context, "roboto_condensed", FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)))
        val b = Typography()
        fun TextStyle.slab(w: FontWeight = FontWeight.Bold) = copy(fontFamily = slab, fontWeight = w)
        fun TextStyle.cond(w: FontWeight? = null) = copy(fontFamily = cond, fontWeight = w ?: fontWeight)
        Typography(
            displayLarge = b.displayLarge.slab(), displayMedium = b.displayMedium.slab(), displaySmall = b.displaySmall.slab(),
            headlineLarge = b.headlineLarge.slab(), headlineMedium = b.headlineMedium.slab(), headlineSmall = b.headlineSmall.slab(),
            titleLarge = b.titleLarge.slab(), titleMedium = b.titleMedium.slab(FontWeight.SemiBold),
            titleSmall = b.titleSmall.cond(FontWeight.Medium),
            bodyLarge = b.bodyLarge.cond(), bodyMedium = b.bodyMedium.cond(), bodySmall = b.bodySmall.cond(),
            labelLarge = b.labelLarge.cond(), labelMedium = b.labelMedium.cond(), labelSmall = b.labelSmall.cond(),
        )
    }
}
