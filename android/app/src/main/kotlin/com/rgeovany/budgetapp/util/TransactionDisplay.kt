package com.rgeovany.budgetapp.util

import com.rgeovany.budgetapp.data.local.dao.TransactionWithCategory

/** What a list row should show — the user's nickname if set, else the bank's own name. */
val TransactionWithCategory.displayName: String
    get() = nickname ?: merchantName ?: description
