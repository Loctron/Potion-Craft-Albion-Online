package com.example.potioncalc.ui.components

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val ru = Locale("ru", "RU")

private fun fmt(pattern: String) = DecimalFormat(pattern, DecimalFormatSymbols(ru)).apply { roundingMode = RoundingMode.HALF_UP }

/** Целые серебра с разделителем разрядов (внутри расчёты без округления). */
fun formatSilver(v: BigDecimal): String = fmt("#,##0").format(v)

/** Цена: до двух знаков после запятой. */
fun formatPrice(v: BigDecimal): String = fmt("#,##0.##").format(v)

fun formatPercent(v: BigDecimal): String = fmt("#,##0.0").format(v)

fun formatQty(q: Int): String = fmt("#,##0").format(q)

/** Со знаком: +126 / −126. */
fun formatSigned(v: BigDecimal): String {
    val rounded = v.setScale(0, RoundingMode.HALF_UP)
    return when {
        rounded.signum() > 0 -> "+" + formatSilver(rounded)
        rounded.signum() < 0 -> "−" + formatSilver(rounded.abs())
        else -> formatSilver(rounded)
    }
}

fun plainPrice(v: BigDecimal): String = v.stripTrailingZeros().toPlainString()
