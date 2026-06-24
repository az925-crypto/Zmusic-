package com.zaaam.Ztube.di

import android.content.Context
import androidx.room.Room
import com.zaaam.Ztube.data.local.LibraryDao
import com.zaaam.Ztube.data.local.ZtubeDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZtubeDatabase =
        Room.databaseBuilder(context, ZtubeDatabase::class.java, "ztube.db").build()

    @Provides
    fun provideLibraryDao(db: ZtubeDatabase): LibraryDao = db.libraryDao()
}
