package io.github.nadfri.nadfriptv.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Users keep their catalogue, positions and playlists across app updates. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), CatalogDatabase::class.java)

    @Test
    fun `version 1 to 2 keeps the data and adds the tv guide`() {
        helper.createDatabase(NAME, 1).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                """INSERT INTO movies (playlistId, remoteId, name, rating, contentHash)
                VALUES (1, 'm1', 'Ligne de fuite', 7.4, 0)""",
            )
        }

        helper.runMigrationsAndValidate(NAME, 2, true).use { db ->
            db.query("SELECT name, rating FROM movies").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("Ligne de fuite")
                assertThat(cursor.getFloat(1)).isEqualTo(7.4f)
            }
            db.execSQL(
                """INSERT INTO epg_programs (playlistId, epgChannelId, startAt, endAt, title)
                VALUES (1, 'ch1.fr', 0, 1, 'Journal')""",
            )
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
