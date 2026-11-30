package io.github.nadfri.nadfriptv

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class NadfriApplication :
    Application(),
    Configuration.Provider,
    SingletonImageLoader.Factory {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var okHttp: Lazy<OkHttpClient>

    /** WorkManager starts on first use with Hilt's factory, so workers get their dependencies. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        if (BuildConfig.DEBUG) installStrictMode()
        super.onCreate()
    }

    /**
     * Posters and logos share the app's HTTP client (built on first use, off the main thread). The
     * memory cache is kept small: old TVs have little heap and the disk cache is there anyway.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttp.get() })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, IMAGE_MEMORY_SHARE).build() }
            .build()

    private companion object {
        /** Share of the app's memory for decoded images. */
        const val IMAGE_MEMORY_SHARE = 0.15
    }
}
