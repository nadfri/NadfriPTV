package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import org.junit.rules.TemporaryFolder
import java.io.File

internal fun TemporaryFolder.preferencesStore(scope: CoroutineScope, name: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(scope = scope) { File(root, "$name.preferences_pb") }
