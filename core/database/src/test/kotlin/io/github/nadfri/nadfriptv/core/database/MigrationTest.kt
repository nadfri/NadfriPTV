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

    @Test
    fun `version 2 to 3 fills the a to z key and adds favourites`() {
        helper.createDatabase(NAME, 2).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                "INSERT INTO movies (playlistId, remoteId, name, contentHash) VALUES (1, 'm1', 'Étoile Noire', 0)",
            )
            db.execSQL("INSERT INTO series (playlistId, remoteId, name, contentHash) VALUES (1, 's1', 'L''Île', 0)")
        }

        helper.runMigrationsAndValidate(NAME, 3, true).use { db ->
            db.query("SELECT sortName FROM movies").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("etoile noire")
            }
            db.query("SELECT sortName FROM series").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("l ile")
            }
            db.execSQL("INSERT INTO favorites (contentType, contentId, playlistId, addedAt) VALUES ('MOVIE', 1, 1, 5)")
        }
    }

    @Test
    fun `version 3 to 4 keeps the episodes and gives them a still`() {
        helper.createDatabase(NAME, 3).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                "INSERT INTO series (id, playlistId, remoteId, name, contentHash, sortName) " +
                    "VALUES (1, 1, 's1', 'S', 0, 's')",
            )
            db.execSQL(
                "INSERT INTO episodes (seriesId, remoteId, season, number, title, contentHash) " +
                    "VALUES (1, 'e1', 1, 1, 'Un', 0)",
            )
        }

        helper.runMigrationsAndValidate(NAME, 4, true).use { db ->
            db.query("SELECT title, imageUrl FROM episodes").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("Un")
                assertThat(cursor.isNull(1)).isTrue()
            }
        }
    }

    @Test
    fun `version 4 to 5 keeps the catalogue and adds the kept sheets`() {
        helper.createDatabase(NAME, 4).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                "INSERT INTO movies (id, playlistId, remoteId, name, contentHash, sortName) " +
                    "VALUES (1, 1, 'm1', 'Ligne de fuite', 0, 'ligne de fuite')",
            )
        }

        helper.runMigrationsAndValidate(NAME, 5, true).use { db ->
            db.query("SELECT name FROM movies").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("Ligne de fuite")
            }
            db.execSQL("INSERT INTO movie_details (movieId, plot) VALUES (1, 'Une fuite.')")
        }
    }

    @Test
    fun `version 5 to 6 keeps the series and adds their new episodes`() {
        helper.createDatabase(NAME, 5).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                "INSERT INTO series (id, playlistId, remoteId, name, contentHash, sortName) " +
                    "VALUES (1, 1, 's1', 'Atlas', 0, 'atlas')",
            )
        }

        helper.runMigrationsAndValidate(NAME, 6, true).use { db ->
            db.query("SELECT name FROM series").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("Atlas")
            }
            db.execSQL(
                "INSERT INTO new_episodes (seriesId, episodes, seasonsKnownBefore, detectedAt) " +
                    "VALUES (1, '1:5', '1', 1)",
            )
        }
    }

    @Test
    fun `version 8 to 9 keeps the series sheets and gives them a trailer`() {
        helper.createDatabase(NAME, 8).use { db ->
            db.execSQL("INSERT INTO playlists (id, name, kind, createdAt) VALUES (1, 'Maison', 'XTREAM', 1)")
            db.execSQL(
                "INSERT INTO series (id, playlistId, remoteId, name, contentHash, sortName) " +
                    "VALUES (1, 1, 's1', 'Atlas', 0, 'atlas')",
            )
            db.execSQL("INSERT INTO series_details (seriesId, plot) VALUES (1, 'Une carte.')")
        }

        helper.runMigrationsAndValidate(NAME, 9, true).use { db ->
            db.query("SELECT plot, trailerYoutubeId FROM series_details").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("Une carte.")
                assertThat(cursor.isNull(1)).isTrue()
            }
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
