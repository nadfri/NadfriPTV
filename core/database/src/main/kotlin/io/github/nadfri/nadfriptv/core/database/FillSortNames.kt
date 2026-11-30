package io.github.nadfri.nadfriptv.core.database

import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.nadfri.nadfriptv.core.common.sortName

/** The A → Z sort key, computed by the app (SQLite cannot remove accents). The next syncs keep it up to date. */
internal class FillSortNames : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        listOf("movies", "series").forEach { table -> fill(db, table) }
    }

    private fun fill(db: SupportSQLiteDatabase, table: String) {
        db.query("SELECT id, name FROM $table").use { cursor ->
            while (cursor.moveToNext()) {
                db.execSQL(
                    "UPDATE $table SET sortName = ? WHERE id = ?",
                    arrayOf<Any>(cursor.getString(1).sortName(), cursor.getLong(0)),
                )
            }
        }
    }
}
