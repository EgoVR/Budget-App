package com.rgeovany.budgetapp.util

import java.time.YearMonth
import java.time.ZoneId

/** [startInclusive, endExclusive) epoch-millis bounds for the given month, plus its "yyyy-MM" key. */
data class MonthRange(val key: String, val startInclusive: Long, val endExclusive: Long)

fun currentMonthRange(zone: ZoneId = ZoneId.systemDefault()): MonthRange {
    val yearMonth = YearMonth.now(zone)
    val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return MonthRange(yearMonth.toString(), start, end)
}
