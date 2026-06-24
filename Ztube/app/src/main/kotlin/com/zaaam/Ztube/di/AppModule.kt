package com.zaaam.Ztube.di

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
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

    // ExoPlayer SINGLETON: di-share antara PlayerScreen (UI), PlaybackService
    // (background + notifikasi), dan MainActivity (PiP). Audio focus + handle
    // headset cabut + wake mode network biar lancar pas background.
    @OptIn(UnstableApi::class)
    @Provides
    @Singleton
    fun provideExoPlayer(@ApplicationContext context: Context): ExoPlayer =
        ExoPlayer.Builder(context)
            .setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZtubeDatabase =
        Room.databaseBuilder(context, ZtubeDatabase::class.java, "ztube.db")
            .fallbackToDestructiveMigration()   // data lokal = cache, aman reset saat skema berubah
            .build()

    @Provides
    fun provideLibraryDao(db: ZtubeDatabase): LibraryDao = db.libraryDao()
}
