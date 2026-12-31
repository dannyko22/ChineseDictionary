package com.chinesedictionary.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DictionaryRepository(private val database: DictionaryDatabase) {

    suspend fun initialize() = withContext(Dispatchers.IO) {
        database.ensureReady()
    }

    suspend fun search(query: String): List<DictionaryEntry> = withContext(Dispatchers.IO) {
        database.search(query)
    }

    suspend fun getById(id: Int): DictionaryEntry? = withContext(Dispatchers.IO) {
        database.getEntryById(id)
    }

    suspend fun getFavoriteIds(): Set<Int> = withContext(Dispatchers.IO) {
        database.getFavoriteIds()
    }

    suspend fun getFavorites(): List<DictionaryEntry> = withContext(Dispatchers.IO) {
        database.getFavorites()
    }

    suspend fun toggleFavorite(entryId: Int): Boolean = withContext(Dispatchers.IO) {
        database.toggleFavorite(entryId)
    }

    fun close() {
        database.close()
    }
}
