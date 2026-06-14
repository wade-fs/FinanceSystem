// di/AppModule.kt
package com.wade.fs.di

import android.content.Context
import androidx.room.Room
import com.wade.fs.data.local.AppDatabase
import com.wade.fs.data.remote.bls.BeaApi
import com.wade.fs.data.remote.bls.BlsApi
import com.wade.fs.data.remote.boj.BojApi
import com.wade.fs.data.remote.cbc.CbcApi
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.data.remote.fred.FredApi
import com.wade.fs.data.remote.moea.CustomsApi
import com.wade.fs.data.remote.moea.MoeaApi
import com.wade.fs.data.remote.ndc.NdcApi
import com.wade.fs.data.remote.twse.TwseApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private fun r(url: String, c: OkHttpClient): Retrofit =
        Retrofit.Builder().baseUrl(url).client(c).addConverterFactory(GsonConverterFactory.create()).build()

    @Provides @Singleton fun provideFredApi(c: OkHttpClient): FredApi =
        r("https://api.stlouisfed.org/fred/", c).create(FredApi::class.java)

    @Provides @Singleton fun provideFinMindApi(c: OkHttpClient): FinMindApi =
        r("https://api.finmindtrade.com/api/v4/", c).create(FinMindApi::class.java)

    @Provides @Singleton fun provideCbcApi(c: OkHttpClient): CbcApi =
        r("https://cpx.cbc.gov.tw/", c).create(CbcApi::class.java)

    @Provides @Singleton fun provideNdcApi(c: OkHttpClient): NdcApi =
        r("https://opendata.gov.tw/", c).create(NdcApi::class.java)

    @Provides @Singleton fun provideMoeaApi(c: OkHttpClient): MoeaApi =
        r("https://opendata.gov.tw/", c).create(MoeaApi::class.java)

    @Provides @Singleton fun provideCustomsApi(c: OkHttpClient): CustomsApi =
        r("https://opendata.gov.tw/", c).create(CustomsApi::class.java)

    @Provides @Singleton fun provideBojApi(c: OkHttpClient): BojApi =
        r("https://www.stat-search.boj.or.jp/", c).create(BojApi::class.java)

    @Provides @Singleton fun provideTwseApi(c: OkHttpClient): TwseApi =
        r("https://www.twse.com.tw/", c).create(TwseApi::class.java)

    @Provides @Singleton fun provideBlsApi(c: OkHttpClient): BlsApi =
        r("https://api.bls.gov/publicAPI/v1/", c).create(BlsApi::class.java)

    @Provides @Singleton fun provideBeaApi(c: OkHttpClient): BeaApi =
        r("https://apps.bea.gov/api/data/", c).create(BeaApi::class.java)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, "fs.db")
            .fallbackToDestructiveMigration().build()

    @Provides fun provideIndicatorDao(db: AppDatabase)    = db.indicatorDao()
    @Provides fun provideFundamentalsDao(db: AppDatabase) = db.fundamentalsDao()
    @Provides fun provideValuationDao(db: AppDatabase)    = db.valuationDao()
    @Provides fun provideQuoteDao(db: AppDatabase)        = db.quoteDao()
}
