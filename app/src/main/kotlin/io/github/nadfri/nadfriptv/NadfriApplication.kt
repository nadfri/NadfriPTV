package io.github.nadfri.nadfriptv

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NadfriApplication : Application() {
    override fun onCreate() {
        if (BuildConfig.DEBUG) installStrictMode()
        super.onCreate()
    }
}
