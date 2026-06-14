// di/AppModule.kt
package com.wade.fs.di

import android.content.Context
import androidx.room.Room
import com.wade.fs.data.local.AppDatabase
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.data.remote.fred.FredApi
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
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    @Provides @Singleton @Named("fred")
    fun provideFredRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.stlouisfed.org/fred/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton @Named("finmind")
    fun provideFinMindRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.finmindtrade.com/api/v4/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton
    fun provideFredApi(@Named("fred") retrofit: Retrofit): FredApi =
        retrofit.create(FredApi::class.java)

    @Provides @Singleton
    fun provideFinMindApi(@Named("finmind") retrofit: Retrofit): FinMindApi =
        retrofit.create(FinMindApi::class.java)

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, "macromon.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideIndicatorDao(db: AppDatabase)    = db.indicatorDao()
    @Provides fun provideFundamentalsDao(db: AppDatabase) = db.fundamentalsDao()
    @Provides fun provideValuationDao(db: AppDatabase)    = db.valuationDao()
    @Provides fun provideQuoteDao(db: AppDatabase)        = db.quoteDao()
}
