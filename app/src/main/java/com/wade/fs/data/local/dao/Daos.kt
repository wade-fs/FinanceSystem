// data/local/dao/Daos.kt
package com.wade.fs.data.local.dao

import androidx.room.*
import com.wade.fs.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface IndicatorDao {
    @Query("SELECT * FROM indicators WHERE country = :country ORDER BY category, name")
    fun getByCountry(country: String): Flow<List<IndicatorEntity>>

    @Query("SELECT * FROM indicators WHERE id = :id")
    fun getById(id: String): Flow<IndicatorEntity?>

    @Query("SELECT * FROM indicators")
    fun getAll(): Flow<List<IndicatorEntity>>

    @Upsert
    suspend fun upsert(entity: IndicatorEntity)

    @Upsert
    suspend fun upsertAll(entities: List<IndicatorEntity>)

    @Query("SELECT MAX(fetchedAt) FROM indicators")
    suspend fun lastFetchTime(): Long?
}

@Dao
interface FundamentalsDao {
    @Query("SELECT * FROM fundamentals WHERE ticker = :ticker ORDER BY period DESC LIMIT 8")
    fun getByTicker(ticker: String): Flow<List<FundamentalsEntity>>

    @Query("SELECT * FROM fundamentals WHERE country = :country ORDER BY ticker, period DESC")
    fun getByCountry(country: String): Flow<List<FundamentalsEntity>>

    @Upsert
    suspend fun upsertAll(entities: List<FundamentalsEntity>)

    @Query("DELETE FROM fundamentals WHERE ticker = :ticker")
    suspend fun deleteByTicker(ticker: String)
}

@Dao
interface ValuationDao {
    @Query("SELECT * FROM valuations WHERE country = :country ORDER BY pe ASC")
    fun getByCountry(country: String): Flow<List<ValuationEntity>>

    @Query("SELECT * FROM valuations WHERE ticker = :ticker")
    fun getByTicker(ticker: String): Flow<ValuationEntity?>

    @Upsert
    suspend fun upsert(entity: ValuationEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ValuationEntity>)
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes WHERE country = :country ORDER BY marketCap IS NULL ASC, marketCap DESC")
    fun getByCountry(country: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE ticker = :ticker")
    fun getByTicker(ticker: String): Flow<QuoteEntity?>

    @Upsert
    suspend fun upsert(entity: QuoteEntity)

    @Upsert
    suspend fun upsertAll(entities: List<QuoteEntity>)

    @Query("SELECT MAX(fetchedAt) FROM quotes WHERE country = :country")
    suspend fun lastFetchTime(country: String): Long?
}
