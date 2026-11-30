package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.EmbyFlowDatabase
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.ServerDao
import com.example.data.remote.EmbyApiService
import com.example.data.remote.HillsIdentityInterceptor
import com.example.player.DeviceCapabilitiesInspector
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(identityInterceptor: HillsIdentityInterceptor): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (com.example.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(identityInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://emby.local/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideEmbyApiService(retrofit: Retrofit): EmbyApiService {
        return retrofit.create(EmbyApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EmbyFlowDatabase {
        return Room.databaseBuilder(
            context,
            EmbyFlowDatabase::class.java,
            "embyflow_database"
        )
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()
    }

    @Provides
    @Singleton
    fun provideServerDao(database: EmbyFlowDatabase): ServerDao {
        return database.serverDao()
    }

    @Provides
    @Singleton
    fun providePlayerPreferencesStore(@ApplicationContext context: Context): PlayerPreferencesStore {
        return PlayerPreferencesStore(context)
    }

    @Provides
    @Singleton
    fun provideDeviceCapabilitiesInspector(@ApplicationContext context: Context): DeviceCapabilitiesInspector {
        return DeviceCapabilitiesInspector(context)
    }
}
