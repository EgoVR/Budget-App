package com.rgeovany.budgetapp.util

import com.rgeovany.budgetapp.data.local.dao.CategoryBudgetProgress
import java.time.LocalDate

/**
 * Projects month-end spend for a category based on how far through the month
 * we are: (spent so far / days elapsed) * days in month. Returns null when
 * there isn't enough signal yet (no limit set, or too early in the month for
 * a projection to mean anything).
 */
fun projectMonthEndCents(spentCents: Long, limitCents: Long, today: LocalDate = LocalDate.now()): Long? {
    if (limitCents <= 0) return null
    val dayOfMonth = today.dayOfMonth
    if (dayOfMonth < 3) return null
    val daysInMonth = today.lengthOfMonth()
    return (spentCents.toDouble() / dayOfMonth * daysInMonth).toLong()
}

/** A one-line pacing observation for this category, or null if nothing noteworthy (on pace, or too early to tell). */
fun CategoryBudgetProgress.pacingMessage(today: LocalDate = LocalDate.now()): String? {
    val projected = projectMonthEndCents(spentCents, limitCents, today) ?: return null
    if (projected <= limitCents) return null
    val overBy = projected - limitCents
    return "At this rate you'll be ${overBy.centsToCurrencyString()} over your $categoryName budget by month-end."
}
