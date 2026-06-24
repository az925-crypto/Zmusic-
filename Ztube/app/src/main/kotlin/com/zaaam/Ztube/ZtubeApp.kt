package com.zaaam.Ztube

import android.app.Application
import android.util.Log
import coil.Coil
import coil.ImageLoader
import com.zaaam.Ztube.data.NewPipeDownloader
import dagger.hilt.android.HiltAndroidApp
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import javax.inject.Inject

@HiltAndroidApp
class ZtubeApp : Application() {

    @Inject lateinit var newPipeDownloader: NewPipeDownloader

    // Flag agar repository bisa retry kalau init pertama gagal.
    var isNewPipeReady = false
        private set

    override fun onCreate() {
        super.onCreate()
        initCoil()
        initNewPipe()
    }

    private fun initCoil() {
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .crossfade(true)
                .build()
        )
    }

    fun initNewPipe() {
        if (isNewPipeReady) return
        try {
            NewPipe.init(
                newPipeDownloader,
                Localization("id", "ID"),
                ContentCountry("ID")
            )
            isNewPipeReady = true
        } catch (e: Exception) {
            Log.e("ZtubeApp", "NewPipe init gagal, akan retry nanti", e)
        }
    }
}
