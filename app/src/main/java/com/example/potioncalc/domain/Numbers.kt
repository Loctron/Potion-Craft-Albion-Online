package com.example.potioncalc.domain

import java.math.BigDecimal

private val DECIMAL_REGEX = Regex("""^(\d+([.,]\d*)?|[.,]\d+)$""")

/** Парсинг не зависит от локали: принимает и точку, и запятую. */
fun parseDecimal(text: String): BigDecimal? {
    val t = text.trim()
    if (!DECIMAL_REGEX.matches(t)) return null
    return t.replace(',', '.').toBigDecimalOrNull()
}

/** Оставляет только цифры и один разделитель (точка или запятая). */
fun filterDecimalInput(text: String): String {
    var sepSeen = false
    val sb = StringBuilder()
    for (c in text) {
        when {
            c.isDigit() -> sb.append(c)
            (c == '.' || c == ',') && !sepSeen -> { sepSeen = true; sb.append(c) }
        }
    }
    return sb.toString()
}
