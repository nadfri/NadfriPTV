package io.github.nadfri.nadfriptv.core.network.di

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.network.http.LocalNetworkAccess
import io.github.nadfri.nadfriptv.core.network.http.LocalNetworkInterceptor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val CONNECT_TIMEOUT_SECONDS = 15L
    private const val READ_TIMEOUT_SECONDS = 60L

    /**
     * One client for the whole app. OkHttp asks for gzip and unpacks it on its own. No logging
     * interceptor, ever: URLs carry the user name and password.
     */
    @Provides
    @Singleton
    fun okHttpClient(localNetwork: LocalNetworkAccess): OkHttpClient =
        OkHttpClient
            .Builder()
            .addInterceptor(LocalNetworkInterceptor(localNetwork))
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain
                        .request()
                        .newBuilder()
                        .header("User-Agent", "NadfriPTV")
                        .build(),
                )
            }.build()

    /** Android 17 asks the user before an app reaches the local network; earlier versions never do. */
    @Provides
    fun localNetworkAccess(
        @ApplicationContext context: Context,
    ): LocalNetworkAccess =
        LocalNetworkAccess {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) ==
                PackageManager.PERMISSION_GRANTED
        }
}
