package com.example.potioncalc.domain.market

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

private const val YEAR_2000_MS = 946_684_800_000L

/**
 * Даты API приходят как «2024-05-01T12:34:56» (UTC, без зоны). «0001-01-01T00:00:00» означает «нет данных».
 */
fun parseApiDate(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val ms = runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
        .recoverCatching { LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC).toEpochMilli() }
        .getOrNull() ?: return null
    return if (ms < YEAR_2000_MS) null else ms
}
