// data/local/AppDatabase.kt
package com.wade.fs.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.wade.fs.data.local.dao.*
import com.wade.fs.data.local.entities.*

@Database(
    entities = [
        IndicatorEntity::class,
        FundamentalsEntity::class,
        ValuationEntity::class,
        QuoteEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun indicatorDao(): IndicatorDao
    abstract fun fundamentalsDao(): FundamentalsDao
    abstract fun valuationDao(): ValuationDao
    abstract fun quoteDao(): QuoteDao
}
