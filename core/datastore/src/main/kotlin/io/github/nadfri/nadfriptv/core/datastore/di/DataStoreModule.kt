package io.github.nadfri.nadfriptv.core.datastore.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.datastore.AesGcmCipher
import io.github.nadfri.nadfriptv.core.datastore.AndroidKeystoreKey
import io.github.nadfri.nadfriptv.core.datastore.CategorySettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.datastore.PlaybackSettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    private const val KEY_ALIAS = "nadfriptv_credentials"

    @Provides
    @Singleton
    fun userPreferences(
        @ApplicationContext context: Context,
        dispatchers: AppDispatchers,
    ) =
        UserPreferencesDataSource(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatchers.io + SupervisorJob())) {
                context.preferencesDataStoreFile("user_preferences")
            },
        )

    @Provides
    @Singleton
    fun categorySettings(
        @ApplicationContext context: Context,
        dispatchers: AppDispatchers,
    ) =
        CategorySettingsDataSource(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatchers.io + SupervisorJob())) {
                context.preferencesDataStoreFile("category_settings")
            },
        )

    @Provides
    @Singleton
    fun playbackSettings(
        @ApplicationContext context: Context,
        dispatchers: AppDispatchers,
    ) =
        PlaybackSettingsDataSource(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatchers.io + SupervisorJob())) {
                context.preferencesDataStoreFile("playback_settings")
            },
        )

    @Provides
    @Singleton
    fun credentialStore(
        @ApplicationContext context: Context,
        dispatchers: AppDispatchers,
    ): CredentialStore {
        val dataStore =
            PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatchers.io + SupervisorJob())) {
                context.preferencesDataStoreFile("credentials")
            }
        val keystoreKey by lazy { AndroidKeystoreKey.getOrCreate(KEY_ALIAS) }
        return CredentialStore(dataStore, AesGcmCipher { keystoreKey }, dispatchers)
    }
}
