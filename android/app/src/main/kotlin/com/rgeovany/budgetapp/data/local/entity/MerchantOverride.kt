package com.rgeovany.budgetapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A "rule" the user sets once and that sticks going forward: a remembered category
 * (so a correction doesn't revert on the next sync) and/or a nickname (so "STEAM GAMES
 * 425-952-0400 WA" can just show as "Steam" in lists — the original name is never
 * changed, only displayed differently; it's still visible on the transaction's own
 * edit/detail screen).
 *
 * [merchantKey] is a substring the user picks (e.g. "steam", "amazon"), not an exact
 * name — any transaction whose merchant name/description contains it (case-insensitive)
 * matches the rule. This catches real-world descriptor variants from the same vendor
 * ("AMAZON.COM*A1B2C", "AMAZON MKTPLACE PMTS") with one rule, though genuinely different
 * abbreviations for the same vendor (e.g. "AMZN" vs "AMAZON") need their own separate
 * rule since they don't share a substring.
 */
@Entity(
    tableName = "merchant_overrides",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("categoryId")],
)
data class MerchantOverrideEntity(
    @androidx.room.PrimaryKey val merchantKey: String,
    val categoryId: Long? = null,
    val nickname: String? = null,
)

/** A starting guess for a transaction's match-text rule — the user can edit it before saving. */
fun guessMatchTextKeyword(merchantName: String?, description: String): String {
    val raw = (merchantName ?: description).trim().lowercase()
    val firstToken = raw.split(Regex("[^a-z0-9]+")).firstOrNull { it.isNotBlank() }
    return firstToken ?: raw
}
