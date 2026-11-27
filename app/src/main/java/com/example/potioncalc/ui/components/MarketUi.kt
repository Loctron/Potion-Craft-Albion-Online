package com.example.potioncalc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.potioncalc.R
import com.example.potioncalc.domain.model.Cities

private const val STALE_AFTER_MS = 6 * 60 * 60 * 1000L

/** Данные старше 6 часов считаем устаревшими (или без даты). */
fun isStale(updatedAt: Long?) = updatedAt == null || System.currentTimeMillis() - updatedAt > STALE_AFTER_MS

@Composable
fun ageText(updatedAt: Long): String {
    val min = ((System.currentTimeMillis() - updatedAt) / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> stringResource(R.string.age_now)
        min < 60 -> stringResource(R.string.age_min, min.toInt())
        min < 48 * 60 -> stringResource(R.string.age_hour, (min / 60).toInt())
        else -> stringResource(R.string.age_day, (min / 1440).toInt())
    }
}

/** Название города; ключи — как в ответе API. */
@Composable
fun cityName(city: String): String {
    val id = when (city) {
        "Caerleon" -> R.string.city_caerleon
        "Bridgewatch" -> R.string.city_bridgewatch
        "Fort Sterling" -> R.string.city_fort_sterling
        "Lymhurst" -> R.string.city_lymhurst
        "Martlock" -> R.string.city_martlock
        "Thetford" -> R.string.city_thetford
        "Brecilien" -> R.string.city_brecilien
        else -> null
    }
    return if (id != null) stringResource(id) else city
}
