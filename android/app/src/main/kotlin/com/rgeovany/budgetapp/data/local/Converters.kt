package com.rgeovany.budgetapp.data.local

import androidx.room.TypeConverter
import com.rgeovany.budgetapp.data.local.entity.TransactionSource

class Converters {
    @TypeConverter
    fun fromTransactionSource(source: TransactionSource): String = source.name

    @TypeConverter
    fun toTransactionSource(value: String): TransactionSource = TransactionSource.valueOf(value)
}
