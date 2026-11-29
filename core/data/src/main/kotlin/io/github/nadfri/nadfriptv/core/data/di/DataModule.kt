package io.github.nadfri.nadfriptv.core.data.di

import android.content.Context
import androidx.core.net.toUri
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.sync.PlaylistFileOpener
import kotlinx.coroutines.Dispatchers
import java.io.FileNotFoundException
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    /** The only place where real dispatchers are named; everything else receives them. */
    @Provides
    @Singleton
    fun dispatchers() = AppDispatchers(io = Dispatchers.IO, default = Dispatchers.Default)

    @Provides
    fun clock() = Clock { System.currentTimeMillis() }

    @Provides
    fun fileOpener(
        @ApplicationContext context: Context,
    ) =
        PlaylistFileOpener { uri ->
            context.contentResolver.openInputStream(uri.toUri())
                ?: throw FileNotFoundException("Playlist file not found")
        }
}
