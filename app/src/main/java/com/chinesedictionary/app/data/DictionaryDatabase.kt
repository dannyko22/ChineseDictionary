package com.chinesedictionary.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileOutputStream

/**
 * Manages the bundled cantodict.db SQLite database and builds an FTS4 index
 * on first launch for fast prefix and full-text lookups across ~220k entries.
 */
class DictionaryDatabase(private val context: Context) {

    @Volatile
    private var db: SQLiteDatabase? = null

    private val lock = Any()

    fun ensureReady() {
        if (db?.isOpen == true) return
        synchronized(lock) {
            if (db?.isOpen == true) return
            val dbFile = context.getDatabasePath(DB_NAME)
            if (!dbFile.exists()) {
                copyFromAssets(dbFile)
            }
            val opened = SQLiteDatabase.openDatabase(
                dbFile.path,
                null,
                SQLiteDatabase.OPEN_READWRITE
            )
            ensureFtsIndex(opened)
            ensureFavoritesTable(opened)
            db = opened
        }
    }

    private fun copyFromAssets(targetFile: File) {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "$DB_NAME.tmp")
        if (tempFile.exists()) tempFile.delete()

        context.assets.open(DB_NAME).use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output, bufferSize = 32 * 1024)
                output.flush()
            }
        }

        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun ensureFtsIndex(database: SQLiteDatabase) {
        val currentVersion = database.version
        if (currentVersion >= FTS_SCHEMA_VERSION && hasFtsTable(database)) {
            return
        }

        database.beginTransaction()
        try {
            database.execSQL("DROP TABLE IF EXISTS $TABLE_FTS")
            database.execSQL(
                "CREATE VIRTUAL TABLE $TABLE_FTS USING fts4(" +
                    "content=\"$TABLE_DICTIONARY\", $COL_DATA, tokenize=unicode61)"
            )
            database.execSQL(
                "INSERT INTO $TABLE_FTS($TABLE_FTS) VALUES('rebuild')"
            )
            database.version = FTS_SCHEMA_VERSION
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    private fun hasFtsTable(database: SQLiteDatabase): Boolean {
        database.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(TABLE_FTS)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    fun search(rawQuery: String, limit: Int = DEFAULT_LIMIT): List<DictionaryEntry> {
        val query = rawQuery.trim()
        if (query.isEmpty()) return emptyList()

        ensureReady()
        val database = db ?: return emptyList()

        val rawResults = if (SearchRanker.containsCjk(query)) {
            searchLike(database, query, limit)
        } else {
            val ftsQuery = buildFtsQuery(query)
            val ftsResults = if (ftsQuery != null) {
                searchFts(database, ftsQuery, limit)
            } else {
                emptyList()
            }
            // Fall back to LIKE if FTS didn't match (e.g., mid-word substring or punctuation)
            if (ftsResults.isNotEmpty()) ftsResults else searchLike(database, query, limit)
        }

        return SearchRanker.rank(rawResults, query)
    }

    private fun searchFts(
        database: SQLiteDatabase,
        ftsQuery: String,
        limit: Int,
    ): List<DictionaryEntry> {
        val results = ArrayList<DictionaryEntry>()
        val sql = "SELECT docid, $COL_DATA FROM $TABLE_FTS WHERE $TABLE_FTS MATCH ? LIMIT ?"
        database.rawQuery(sql, arrayOf(ftsQuery, limit.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val data = cursor.getString(1) ?: continue
                results.add(DictionaryEntryParser.parse(id, data))
            }
        }
        return results
    }

    private fun searchLike(
        database: SQLiteDatabase,
        query: String,
        limit: Int,
    ): List<DictionaryEntry> {
        val results = ArrayList<DictionaryEntry>()
        val escaped = query
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        val pattern = "%$escaped%"

        val sql = "SELECT $COL_ID, $COL_DATA FROM $TABLE_DICTIONARY " +
            "WHERE $COL_DATA LIKE ? ESCAPE '\\' LIMIT ?"
        database.rawQuery(sql, arrayOf(pattern, limit.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val data = cursor.getString(1) ?: continue
                results.add(DictionaryEntryParser.parse(id, data))
            }
        }
        return results
    }

    private fun ensureFavoritesTable(database: SQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLE_FAVORITES (" +
                "$COL_FAV_ENTRY_ID INTEGER PRIMARY KEY, " +
                "$COL_FAV_CREATED_AT INTEGER NOT NULL)"
        )
    }

    fun getFavoriteIds(): Set<Int> {
        ensureReady()
        val database = db ?: return emptySet()
        val ids = LinkedHashSet<Int>()
        database.rawQuery(
            "SELECT $COL_FAV_ENTRY_ID FROM $TABLE_FAVORITES ORDER BY $COL_FAV_CREATED_AT DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                ids.add(cursor.getInt(0))
            }
        }
        return ids
    }

    fun getFavorites(): List<DictionaryEntry> {
        ensureReady()
        val database = db ?: return emptyList()
        val results = ArrayList<DictionaryEntry>()
        val sql = "SELECT d.$COL_ID, d.$COL_DATA FROM $TABLE_DICTIONARY d " +
            "INNER JOIN $TABLE_FAVORITES f ON d.$COL_ID = f.$COL_FAV_ENTRY_ID " +
            "ORDER BY f.$COL_FAV_CREATED_AT DESC"
        database.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(0)
                val data = cursor.getString(1) ?: continue
                results.add(DictionaryEntryParser.parse(id, data))
            }
        }
        return results
    }

    fun toggleFavorite(entryId: Int): Boolean {
        ensureReady()
        val database = db ?: return false
        val exists = database.rawQuery(
            "SELECT 1 FROM $TABLE_FAVORITES WHERE $COL_FAV_ENTRY_ID = ? LIMIT 1",
            arrayOf(entryId.toString())
        ).use { it.moveToFirst() }

        return if (exists) {
            database.delete(
                TABLE_FAVORITES,
                "$COL_FAV_ENTRY_ID = ?",
                arrayOf(entryId.toString())
            )
            false
        } else {
            database.execSQL(
                "INSERT OR REPLACE INTO $TABLE_FAVORITES ($COL_FAV_ENTRY_ID, $COL_FAV_CREATED_AT) VALUES (?, ?)",
                arrayOf<Any>(entryId, System.currentTimeMillis())
            )
            true
        }
    }

    fun getEntryById(id: Int): DictionaryEntry? {
        ensureReady()
        val database = db ?: return null
        database.rawQuery(
            "SELECT $COL_ID, $COL_DATA FROM $TABLE_DICTIONARY WHERE $COL_ID = ? LIMIT 1",
            arrayOf(id.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val data = cursor.getString(1) ?: return null
                return DictionaryEntryParser.parse(cursor.getInt(0), data)
            }
        }
        return null
    }

    fun close() {
        synchronized(lock) {
            db?.close()
            db = null
        }
    }

    companion object {
        private const val DB_NAME = "cantodict.db"
        private const val TABLE_DICTIONARY = "cantodict"
        private const val TABLE_FTS = "cantodict_fts"
        private const val TABLE_FAVORITES = "favorites"
        private const val COL_ID = "_id"
        private const val COL_DATA = "data"
        private const val COL_FAV_ENTRY_ID = "entry_id"
        private const val COL_FAV_CREATED_AT = "created_at"
        private const val FTS_SCHEMA_VERSION = 2
        private const val DEFAULT_LIMIT = 500

        /**
         * Converts user input into a safe FTS4 prefix query (e.g., "good morn" -> "good* morn*").
         * Returns null if no valid alphanumeric tokens remain.
         */
        internal fun buildFtsQuery(input: String): String? {
            val tokens = input
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return null
            return tokens.joinToString(" ") { "$it*" }
        }
    }
}
